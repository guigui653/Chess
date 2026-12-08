package chess.ia;

import chess.jogadores.Jogador;
import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Peca;
import chess.modelo.Tabuleiro;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Minimax com poda alfa-beta + quiescência + aprofundamento iterativo + tabela de transposição.
 * Com relógio, a IA divide o tempo que tem e para de pensar quando o prazo acaba.
 */
public class IAAlfaBeta implements Jogador {

    private static final int MATE = 1_000_000;
    private static final int LIMITE_MATE = MATE - 1000;
    private static final int LANCES_QUE_AINDA_FALTAM = 30;   // "tempo do lance = restante / 30"
    private static final long TEMPO_MINIMO_MS = 50;

    // ----- Tabela de transposição -----
    private static final int TAMANHO_TABELA = 1 << 19;       // 2^19 = 524.288 posições
    private static final byte EXATO = 0;                     // a nota é exatamente esta
    private static final byte MINIMO = 1;                    // a nota é PELO MENOS esta (houve corte)
    private static final byte MAXIMO = 2;                    // a nota é NO MÁXIMO esta

    /** O que a tabela lembra sobre uma posição. */
    private record Entrada(long chave, int profundidade, int nota, byte tipo, Lance melhor) {
    }

    private final Entrada[] tabela = new Entrada[TAMANHO_TABELA];
    private Cor corDaTabela;                    // as notas são do ponto de vista desta cor

    private final Avaliador avaliador;
    private final int profundidade;              // a profundidade MÁXIMA (a do nível escolhido)
    private final boolean embaralhar;
    private boolean mostrarDetalhes = true;
    private boolean usarQuiescencia = true;
    private long posicoesAnalisadas;
    private long acertosNaTabela;

    private long tempoPadraoPorLance = 0;        // usado quando NÃO há relógio (0 = sem limite)
    private long tempoParaEsteLance = 0;         // 0 = sem limite
    private long prazo;                          // o instante (em ms) em que a busca tem que parar

    /** Sinal interno de "pare tudo e volte": o tempo acabou ou a partida foi cancelada. */
    private static final class TempoEsgotado extends RuntimeException {
        TempoEsgotado() {
            super(null, null, false, false);     // sem "stack trace": fica bem mais rápida de lançar
        }
    }

    public IAAlfaBeta(Avaliador avaliador, int profundidade) {
        this(avaliador, profundidade, true);
    }

    /** "embaralhar = false" serve para comparações justas (sempre a mesma ordem). */
    public IAAlfaBeta(Avaliador avaliador, int profundidade, boolean embaralhar) {
        this.avaliador = avaliador;
        this.profundidade = profundidade;
        this.embaralhar = embaralhar;
    }

    /** Para de imprimir as estatísticas de cada lance. Devolve a própria IA (para encadear). */
    public IAAlfaBeta silenciosa() {
        this.mostrarDetalhes = false;
        return this;
    }

    /** Desliga a quiescência (útil para comparar a força com e sem). */
    public IAAlfaBeta semQuiescencia() {
        this.usarQuiescencia = false;
        return this;
    }

    /** Em partidas SEM relógio, pensa no máximo este tempo por lance (útil para profundidades altas). */
    public IAAlfaBeta comTempoPorLance(long ms) {
        this.tempoPadraoPorLance = ms;
        return this;
    }

    /** A partida avisa o tempo antes de cada lance: a IA decide quanto vai gastar. */
    @Override
    public void informarTempo(long restanteMs) {
        if (restanteMs < 0) {
            tempoParaEsteLance = tempoPadraoPorLance;                        // sem relógio
        } else {
            tempoParaEsteLance = Math.max(TEMPO_MINIMO_MS, restanteMs / LANCES_QUE_AINDA_FALTAM);
        }
    }

    @Override
    public Lance escolherLance(Tabuleiro tabuleiro) {
        Cor minhaCor = tabuleiro.getVez();
        if (minhaCor != corDaTabela) {
            Arrays.fill(tabela, null);          // notas guardadas do ponto de vista da outra cor: não servem
            corDaTabela = minhaCor;
        }
        posicoesAnalisadas = 0;
        acertosNaTabela = 0;
        long inicio = System.currentTimeMillis();
        prazo = (tempoParaEsteLance > 0) ? inicio + tempoParaEsteLance : Long.MAX_VALUE;

        List<Lance> lances = new ArrayList<>(GeradorLances.legais(tabuleiro));
        if (embaralhar) {
            Collections.shuffle(lances);
        }
        ordenar(tabuleiro, lances);

        Lance melhorLance = lances.get(0);      // resposta de emergência, se nem a camada 1 terminar
        int melhorNota = 0;
        int profundidadeCompleta = 0;

        // Aprofundamento iterativo: camada 1, depois 2, depois 3... até o máximo ou até o tempo acabar
        for (int prof = 1; prof <= profundidade; prof++) {
            Lance melhorDaCamada = null;
            int alfa = Integer.MIN_VALUE;
            try {
                for (Lance lance : lances) {
                    int nota = alfaBeta(tabuleiro.aplicar(lance), prof - 1, alfa, Integer.MAX_VALUE, minhaCor, 1);
                    if (melhorDaCamada == null || nota > alfa) {
                        alfa = nota;
                        melhorDaCamada = lance;
                    }
                }
            } catch (TempoEsgotado e) {
                break;          // camada incompleta: não dá para confiar nela, fica com a anterior
            }

            melhorLance = melhorDaCamada;
            melhorNota = alfa;
            profundidadeCompleta = prof;

            // O melhor lance desta camada é o primeiro a ser testado na próxima (mais cortes!)
            lances.remove(melhorLance);
            lances.add(0, melhorLance);

            if (Math.abs(melhorNota) >= LIMITE_MATE) {
                break;          // achou um mate (ou viu que vai levar): pensar mais não muda nada
            }
            long decorrido = System.currentTimeMillis() - inicio;
            if (tempoParaEsteLance > 0 && decorrido > tempoParaEsteLance / 2) {
                break;          // a próxima camada demoraria bem mais do que o que sobrou
            }
        }

        if (mostrarDetalhes) {
            long tempo = System.currentTimeMillis() - inicio;
            System.out.println("[" + nome() + "] chegou à profundidade " + profundidadeCompleta
                    + ", analisou " + posicoesAnalisadas + " posições em " + tempo
                    + " ms, a tabela ajudou " + acertosNaTabela + " vezes (nota: " + melhorNota + ")");
        }
        return melhorLance;
    }

    /** A cada 1024 posições, confere o relógio e se a partida foi cancelada. */
    private void verificarTempo() {
        if (posicoesAnalisadas % 1024 == 0
                && (System.currentTimeMillis() > prazo || Thread.currentThread().isInterrupted())) {
            throw new TempoEsgotado();
        }
    }

    private int alfaBeta(Tabuleiro t, int prof, int alfa, int beta, Cor minhaCor, int distancia) {
        posicoesAnalisadas++;
        verificarTempo();
        List<Lance> lances = GeradorLances.legais(t);

        if (lances.isEmpty()) {
            return notaDeFimDeJogo(t, minhaCor, distancia);
        }
        if (prof == 0) {
            // Em vez de avaliar direto, "acalma" a posição antes
            return usarQuiescencia
                    ? quiescencia(t, lances, alfa, beta, minhaCor, distancia)
                    : avaliador.avaliar(t, minhaCor);
        }

        // ----- 1) "Já vi esta posição antes?" -----
        long chave = Zobrist.hash(t);
        int indice = (int) (chave & (TAMANHO_TABELA - 1));     // os últimos 19 bits viram a "gaveta"
        int alfaOriginal = alfa;
        int betaOriginal = beta;
        Lance lanceDaTabela = null;

        Entrada guardada = tabela[indice];
        if (guardada != null && guardada.chave() == chave) {
            lanceDaTabela = guardada.melhor();
            if (guardada.profundidade() >= prof) {             // só confia se olhou pelo menos tão fundo
                acertosNaTabela++;
                switch (guardada.tipo()) {
                    case EXATO -> {
                        return guardada.nota();
                    }
                    case MINIMO -> alfa = Math.max(alfa, guardada.nota());
                    default -> beta = Math.min(beta, guardada.nota());
                }
                if (alfa >= beta) {
                    return guardada.nota();
                }
            }
        }

        // ----- 2) Busca normal, testando primeiro o melhor lance da última vez -----
        ordenar(t, lances);
        if (lanceDaTabela != null && lances.remove(lanceDaTabela)) {
            lances.add(0, lanceDaTabela);
        }

        Lance melhor = null;
        int resultado;
        if (t.getVez() == minhaCor) {
            for (Lance lance : lances) {
                int nota = alfaBeta(t.aplicar(lance), prof - 1, alfa, beta, minhaCor, distancia + 1);
                if (nota > alfa) {
                    alfa = nota;
                    melhor = lance;
                }
                if (alfa >= beta) {
                    break;
                }
            }
            resultado = alfa;
        } else {
            for (Lance lance : lances) {
                int nota = alfaBeta(t.aplicar(lance), prof - 1, alfa, beta, minhaCor, distancia + 1);
                if (nota < beta) {
                    beta = nota;
                    melhor = lance;
                }
                if (alfa >= beta) {
                    break;
                }
            }
            resultado = beta;
        }

        // ----- 3) Anota na tabela para a próxima vez -----
        guardar(indice, chave, prof, resultado, alfaOriginal, betaOriginal, melhor);
        return resultado;
    }

    private void guardar(int indice, long chave, int prof, int nota, int alfaOriginal, int betaOriginal, Lance melhor) {
        if (Math.abs(nota) >= LIMITE_MATE) {
            return;     // notas de mate dependem da distância até a raiz: guardar daria confusão
        }
        byte tipo;
        if (nota <= alfaOriginal) {
            tipo = MAXIMO;          // ninguém passou do alfa: a nota real pode ser ainda menor
        } else if (nota >= betaOriginal) {
            tipo = MINIMO;          // houve corte: a nota real pode ser ainda maior
        } else {
            tipo = EXATO;
        }
        tabela[indice] = new Entrada(chave, prof, nota, tipo, melhor);
    }

    /**
     * Busca de quiescência: depois do limite de profundidade, continua analisando
     * SÓ capturas e promoções, até a posição ficar "calma".
     *
     * @param lances os lances legais desta posição (já calculados por quem chamou)
     */
    private int quiescencia(Tabuleiro t, List<Lance> lances, int alfa, int beta, Cor minhaCor, int distancia) {
        boolean minhaVez = t.getVez() == minhaCor;

        // "Ficar parado": a nota SEM capturar nada é o piso (para mim) ou o teto (para ele)
        int parado = avaliador.avaliar(t, minhaCor);
        if (minhaVez) {
            if (parado >= beta) return parado;       // já é bom demais: o adversário evitaria
            alfa = Math.max(alfa, parado);
        } else {
            if (parado <= alfa) return parado;       // já é ruim demais para ele: eu evitaria
            beta = Math.min(beta, parado);
        }

        // Só os lances "barulhentos"
        List<Lance> taticos = new ArrayList<>();
        for (Lance l : lances) {
            if (ehTatico(t, l)) {
                taticos.add(l);
            }
        }
        ordenar(t, taticos);

        for (Lance lance : taticos) {
            Tabuleiro depois = t.aplicar(lance);
            posicoesAnalisadas++;
            verificarTempo();
            List<Lance> respostas = GeradorLances.legais(depois);

            int nota = respostas.isEmpty()
                    ? notaDeFimDeJogo(depois, minhaCor, distancia + 1)
                    : quiescencia(depois, respostas, alfa, beta, minhaCor, distancia + 1);

            if (minhaVez) {
                alfa = Math.max(alfa, nota);
            } else {
                beta = Math.min(beta, nota);
            }
            if (alfa >= beta) {
                break;
            }
        }
        return minhaVez ? alfa : beta;
    }

    /** Captura ou promoção: os lances que mudam o material de forma brusca. */
    private static boolean ehTatico(Tabuleiro t, Lance l) {
        return t.get(l.para()) != null || l.promocao() != null;
    }

    private static int notaDeFimDeJogo(Tabuleiro t, Cor minhaCor, int distancia) {
        if (!GeradorLances.emXeque(t)) {
            return 0;                                           // afogamento
        }
        return (t.getVez() == minhaCor) ? -MATE + distancia : MATE - distancia;
    }

    /** Capturas primeiro: vítima valiosa + atacante barato no topo da lista (MVV-LVA). */
    private static void ordenar(Tabuleiro t, List<Lance> lances) {
        lances.sort(Comparator.comparingInt(lance -> -prioridade(t, lance)));
    }

    private static int prioridade(Tabuleiro t, Lance lance) {
        int pontos = 0;
        Peca vitima = t.get(lance.para());
        if (vitima != null) {
            Peca atacante = t.get(lance.de());
            pontos += 10 * vitima.tipo().getValor() - atacante.tipo().getValor();
        }
        if (lance.promocao() != null) {
            pontos += lance.promocao().getValor();
        }
        return pontos;
    }

    @Override
    public String nome() {
        return avaliador.nome() + " (prof. " + profundidade + ")";
    }
}