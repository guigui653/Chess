package chess.ia;

import chess.modelo.Cor;
import chess.modelo.Peca;
import chess.modelo.Tabuleiro;
import chess.modelo.TipoPeca;

/**
 * Avaliação clássica: material + posição das peças ("tabelas de casas").
 * As outras personalidades herdam daqui e somam seus próprios bônus.
 */
public class AvaliadorEquilibrado implements Avaliador {

    // Tabelas do ponto de vista das BRANCAS.
    // ATENÇÃO: a primeira linha do vetor é a fileira 1 (índices 0 a 7 = a1 a h1).
    private static final int[] PEAO = {
            0,  0,  0,  0,  0,  0,  0,  0,     // fileira 1
            5, 10, 10,-20,-20, 10, 10,  5,     // fileira 2: peões de d e e devem avançar
            5, -5,-10,  0,  0,-10, -5,  5,     // fileira 3
            0,  0,  0, 20, 20,  0,  0,  0,     // fileira 4: centro!
            5,  5, 10, 25, 25, 10,  5,  5,     // fileira 5
            10, 10, 20, 30, 30, 20, 10, 10,     // fileira 6
            50, 50, 50, 50, 50, 50, 50, 50,     // fileira 7: quase promovendo
            0,  0,  0,  0,  0,  0,  0,  0      // fileira 8
    };
    private static final int[] CAVALO = {
            -50,-40,-30,-30,-30,-30,-40,-50,
            -40,-20,  0,  5,  5,  0,-20,-40,
            -30,  5, 10, 15, 15, 10,  5,-30,
            -30,  0, 15, 20, 20, 15,  0,-30,
            -30,  5, 15, 20, 20, 15,  5,-30,
            -30,  0, 10, 15, 15, 10,  0,-30,
            -40,-20,  0,  0,  0,  0,-20,-40,
            -50,-40,-30,-30,-30,-30,-40,-50
    };
    private static final int[] BISPO = {
            -20,-10,-10,-10,-10,-10,-10,-20,
            -10,  5,  0,  0,  0,  0,  5,-10,
            -10, 10, 10, 10, 10, 10, 10,-10,
            -10,  0, 10, 10, 10, 10,  0,-10,
            -10,  5,  5, 10, 10,  5,  5,-10,
            -10,  0,  5, 10, 10,  5,  0,-10,
            -10,  0,  0,  0,  0,  0,  0,-10,
            -20,-10,-10,-10,-10,-10,-10,-20
    };
    private static final int[] TORRE = {
            0,  0,  0,  5,  5,  0,  0,  0,
            -5,  0,  0,  0,  0,  0,  0, -5,
            -5,  0,  0,  0,  0,  0,  0, -5,
            -5,  0,  0,  0,  0,  0,  0, -5,
            -5,  0,  0,  0,  0,  0,  0, -5,
            -5,  0,  0,  0,  0,  0,  0, -5,
            5, 10, 10, 10, 10, 10, 10,  5,   // fileira 7: torre adora atacar os peões inimigos
            0,  0,  0,  0,  0,  0,  0,  0
    };
    private static final int[] DAMA = {
            -20,-10,-10, -5, -5,-10,-10,-20,
            -10,  0,  5,  0,  0,  0,  0,-10,
            -10,  5,  5,  5,  5,  5,  0,-10,
            0,  0,  5,  5,  5,  5,  0, -5,
            -5,  0,  5,  5,  5,  5,  0, -5,
            -10,  0,  5,  5,  5,  5,  0,-10,
            -10,  0,  0,  0,  0,  0,  0,-10,
            -20,-10,-10, -5, -5,-10,-10,-20
    };
    private static final int[] REI = {
            20, 30, 10,  0,  0, 10, 30, 20,   // fileira 1: depois do roque (g1, b1) é o ideal
            20, 20,  0,  0,  0,  0, 20, 20,
            -10,-20,-20,-20,-20,-20,-20,-10,
            -20,-30,-30,-40,-40,-30,-30,-20,
            -30,-40,-40,-50,-50,-40,-40,-30,   // rei no centro do tabuleiro: PERIGO
            -30,-40,-40,-50,-50,-40,-40,-30,
            -30,-40,-40,-50,-50,-40,-40,-30,
            -30,-40,-40,-50,-50,-40,-40,-30
    };

    @Override
    public int avaliar(Tabuleiro t, Cor minhaCor) {
        int nota = 0;
        for (int casa = 0; casa < 64; casa++) {
            Peca p = t.get(casa);
            if (p == null) {
                continue;
            }
            int casaNaTabela = (p.cor() == Cor.BRANCO) ? casa : casa ^ 56;   // espelha para as pretas
            int valor = p.tipo().getValor() + tabela(p.tipo())[casaNaTabela];
            nota += (p.cor() == minhaCor) ? valor : -valor;
        }
        return nota + bonusPersonalidade(t, minhaCor);
    }

    /**
     * "Gancho" para as personalidades: a classe-mãe não soma nada,
     * as classes-filhas sobrescrevem este método com o seu próprio estilo.
     */
    protected int bonusPersonalidade(Tabuleiro t, Cor minhaCor) {
        return 0;
    }

    /** Distância "de rei" entre duas casas: quantos passos de rei separam uma da outra. */
    protected static int distancia(int a, int b) {
        int dc = Math.abs(Tabuleiro.coluna(a) - Tabuleiro.coluna(b));
        int dl = Math.abs(Tabuleiro.linha(a) - Tabuleiro.linha(b));
        return Math.max(dc, dl);
    }

    private static int[] tabela(TipoPeca tipo) {
        return switch (tipo) {
            case PEAO -> PEAO;
            case CAVALO -> CAVALO;
            case BISPO -> BISPO;
            case TORRE -> TORRE;
            case DAMA -> DAMA;
            case REI -> REI;
        };
    }
}