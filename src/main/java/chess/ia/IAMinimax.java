package chess.ia;

import chess.jogadores.Jogador;
import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pensa vários lances à frente: supõe que o adversário sempre faz a melhor jogada dele.
 */
public class IAMinimax implements Jogador {

    private static final int MATE = 1_000_000;

    private final Avaliador avaliador;
    private final int profundidade;
    private long posicoesAnalisadas;   // só para curiosidade: quantas posições a IA olhou

    public IAMinimax(Avaliador avaliador, int profundidade) {
        this.avaliador = avaliador;
        this.profundidade = profundidade;
    }

    @Override
    public Lance escolherLance(Tabuleiro tabuleiro) {
        Cor minhaCor = tabuleiro.getVez();
        posicoesAnalisadas = 0;
        long inicio = System.currentTimeMillis();

        List<Lance> lances = new ArrayList<>(GeradorLances.legais(tabuleiro));
        Collections.shuffle(lances);

        Lance melhorLance = null;
        int melhorNota = Integer.MIN_VALUE;

        for (Lance lance : lances) {
            // Depois do meu lance, é a vez DELE: o minimax continua com profundidade - 1
            int nota = minimax(tabuleiro.aplicar(lance), profundidade - 1, minhaCor, 1);
            if (nota > melhorNota) {
                melhorNota = nota;
                melhorLance = lance;
            }
        }

        long tempo = System.currentTimeMillis() - inicio;
        System.out.println("[" + nome() + "] analisou " + posicoesAnalisadas
                + " posições em " + tempo + " ms (nota: " + melhorNota + ")");
        return melhorLance;
    }

    /**
     * Devolve a nota da posição, do ponto de vista de "minhaCor",
     * supondo que os dois lados jogam o melhor possível daqui em diante.
     *
     * @param distancia quantos lances já foram "imaginados" desde a posição real
     */
    private int minimax(Tabuleiro t, int prof, Cor minhaCor, int distancia) {
        posicoesAnalisadas++;
        List<Lance> lances = GeradorLances.legais(t);

        // Fim de jogo nesta linha imaginária?
        if (lances.isEmpty()) {
            if (!GeradorLances.emXeque(t)) {
                return 0;                                   // afogamento = empate
            }
            // Xeque-mate! Quanto mais perto, mais forte a nota (por isso a "distancia")
            if (t.getVez() == minhaCor) {
                return -MATE + distancia;                   // EU levei mate: péssimo
            } else {
                return MATE - distancia;                    // EU dei mate: ótimo
            }
        }

        // Chegou no limite da profundidade: para de imaginar e avalia
        if (prof == 0) {
            return avaliador.avaliar(t, minhaCor);
        }

        if (t.getVez() == minhaCor) {
            // MAX: é a minha vez, escolho a MAIOR nota
            int melhor = Integer.MIN_VALUE;
            for (Lance lance : lances) {
                int nota = minimax(t.aplicar(lance), prof - 1, minhaCor, distancia + 1);
                melhor = Math.max(melhor, nota);
            }
            return melhor;
        } else {
            // MIN: é a vez do adversário, ele escolhe a MENOR nota (a pior pra mim)
            int pior = Integer.MAX_VALUE;
            for (Lance lance : lances) {
                int nota = minimax(t.aplicar(lance), prof - 1, minhaCor, distancia + 1);
                pior = Math.min(pior, nota);
            }
            return pior;
        }
    }

    @Override
    public String nome() {
        return "IA Minimax (" + profundidade + ")";
    }
}