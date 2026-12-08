package chess.ia;

import chess.modelo.Cor;
import chess.modelo.Peca;
import chess.modelo.Tabuleiro;

import java.util.Random;

/**
 * Hash de Zobrist: transforma uma posição num número de 64 bits, a "impressão digital" dela.
 * Posições iguais dão sempre o mesmo número.
 */
public final class Zobrist {

    private static final long[][] PECAS = new long[12][64];    // [tipo e cor da peça][casa]
    private static final long VEZ_DAS_PRETAS;
    private static final long[] ROQUES = new long[4];          // curto/longo de brancas/pretas
    private static final long[] EN_PASSANT = new long[8];      // um para cada coluna

    // Bloco "static": roda UMA vez, quando a classe é usada pela primeira vez
    static {
        Random sorteio = new Random(1970);          // semente fixa: os mesmos números em toda execução
        for (int peca = 0; peca < 12; peca++) {
            for (int casa = 0; casa < 64; casa++) {
                PECAS[peca][casa] = sorteio.nextLong();
            }
        }
        VEZ_DAS_PRETAS = sorteio.nextLong();
        for (int i = 0; i < 4; i++) {
            ROQUES[i] = sorteio.nextLong();
        }
        for (int i = 0; i < 8; i++) {
            EN_PASSANT[i] = sorteio.nextLong();
        }
    }

    private Zobrist() {
    }

    public static long hash(Tabuleiro t) {
        long h = 0;
        for (int casa = 0; casa < 64; casa++) {
            Peca p = t.get(casa);
            if (p != null) {
                h ^= PECAS[indice(p)][casa];
            }
        }
        if (t.getVez() == Cor.PRETO) {
            h ^= VEZ_DAS_PRETAS;
        }
        if (t.podeRoqueCurto(Cor.BRANCO)) h ^= ROQUES[0];
        if (t.podeRoqueLongo(Cor.BRANCO)) h ^= ROQUES[1];
        if (t.podeRoqueCurto(Cor.PRETO)) h ^= ROQUES[2];
        if (t.podeRoqueLongo(Cor.PRETO)) h ^= ROQUES[3];
        if (t.getEnPassant() >= 0) {
            h ^= EN_PASSANT[Tabuleiro.coluna(t.getEnPassant())];
        }
        return h;
    }

    /** 6 tipos × 2 cores = 12 combinações: de 0 a 11. */
    private static int indice(Peca p) {
        return p.tipo().ordinal() * 2 + p.cor().ordinal();
    }
}
