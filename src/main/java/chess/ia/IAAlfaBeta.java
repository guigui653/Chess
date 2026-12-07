package chess.ia;

import chess.jogadores.Jogador;
import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Peca;
import chess.modelo.Tabuleiro;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Minimax com poda alfa-beta + busca de quiescência.
 */
public class IAAlfaBeta implements Jogador {

    private static final int MATE = 1_000_000;

    private final Avaliador avaliador;
    private final int profundidade;
    private final boolean embaralhar;
    private boolean mostrarDetalhes = true;
    private boolean usarQuiescencia = true;
    private long posicoesAnalisadas;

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

    @Override
    public Lance escolherLance(Tabuleiro tabuleiro) {
        Cor minhaCor = tabuleiro.getVez();
        posicoesAnalisadas = 0;
        long inicio = System.currentTimeMillis();

        List<Lance> lances = new ArrayList<>(GeradorLances.legais(tabuleiro));
        if (embaralhar) {
            Collections.shuffle(lances);
        }
        ordenar(tabuleiro, lances);

        Lance melhorLance = lances.get(0);
        int alfa = Integer.MIN_VALUE;
        int beta = Integer.MAX_VALUE;

        for (Lance lance : lances) {
            if (Thread.currentThread().isInterrupted()) {
                break;      // a partida foi cancelada: para de pensar
            }
            int nota = alfaBeta(tabuleiro.aplicar(lance), profundidade - 1, alfa, beta, minhaCor, 1);
            if (nota > alfa) {
                alfa = nota;
                melhorLance = lance;
            }
        }

        if (mostrarDetalhes) {
            long tempo = System.currentTimeMillis() - inicio;
            System.out.println("[" + nome() + "] analisou " + posicoesAnalisadas
                    + " posições em " + tempo + " ms (nota: " + alfa + ")");
        }
        return melhorLance;
    }

    private int alfaBeta(Tabuleiro t, int prof, int alfa, int beta, Cor minhaCor, int distancia) {
        posicoesAnalisadas++;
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

        ordenar(t, lances);

        if (t.getVez() == minhaCor) {
            for (Lance lance : lances) {
                int nota = alfaBeta(t.aplicar(lance), prof - 1, alfa, beta, minhaCor, distancia + 1);
                alfa = Math.max(alfa, nota);
                if (alfa >= beta) {
                    break;
                }
            }
            return alfa;
        } else {
            for (Lance lance : lances) {
                int nota = alfaBeta(t.aplicar(lance), prof - 1, alfa, beta, minhaCor, distancia + 1);
                beta = Math.min(beta, nota);
                if (alfa >= beta) {
                    break;
                }
            }
            return beta;
        }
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