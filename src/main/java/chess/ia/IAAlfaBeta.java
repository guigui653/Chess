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
 * Minimax com poda alfa-beta: mesmo resultado do minimax, analisando MUITO menos posições.
 */
public class IAAlfaBeta implements Jogador {

    private static final int MATE = 1_000_000;

    private final Avaliador avaliador;
    private final int profundidade;
    private final boolean embaralhar;
    private boolean mostrarDetalhes = true;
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

    @Override
    public Lance escolherLance(Tabuleiro tabuleiro) {
        Cor minhaCor = tabuleiro.getVez();
        posicoesAnalisadas = 0;
        long inicio = System.currentTimeMillis();

        List<Lance> lances = new ArrayList<>(GeradorLances.legais(tabuleiro));
        if (embaralhar) {
            Collections.shuffle(lances);    // variedade entre lances de nota igual
        }
        ordenar(tabuleiro, lances);         // capturas boas primeiro (a ordenação é "estável":
        // lances de mesma prioridade mantêm a ordem sorteada)

        Lance melhorLance = lances.get(0);
        int alfa = Integer.MIN_VALUE;       // o melhor que eu já garanti
        int beta = Integer.MAX_VALUE;

        for (Lance lance : lances) {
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
            if (!GeradorLances.emXeque(t)) {
                return 0;                                       // afogamento
            }
            return (t.getVez() == minhaCor) ? -MATE + distancia : MATE - distancia;
        }
        if (prof == 0) {
            return avaliador.avaliar(t, minhaCor);
        }

        ordenar(t, lances);

        if (t.getVez() == minhaCor) {
            // MAX: tento AUMENTAR o alfa
            for (Lance lance : lances) {
                int nota = alfaBeta(t.aplicar(lance), prof - 1, alfa, beta, minhaCor, distancia + 1);
                alfa = Math.max(alfa, nota);
                if (alfa >= beta) {
                    break;      // PODA: o adversário nunca deixaria chegar aqui
                }
            }
            return alfa;
        } else {
            // MIN: o adversário tenta DIMINUIR o beta
            for (Lance lance : lances) {
                int nota = alfaBeta(t.aplicar(lance), prof - 1, alfa, beta, minhaCor, distancia + 1);
                beta = Math.min(beta, nota);
                if (alfa >= beta) {
                    break;      // PODA: eu nunca escolheria este caminho
                }
            }
            return beta;
        }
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