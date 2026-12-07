package chess.modelo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes de "perft": contam todas as posições possíveis até certa profundidade.
 * Os números esperados são oficiais, conferidos por todos os programas de xadrez.
 */
class GeradorLancesTest {

    /** Conta quantas posições existem depois de "profundidade" lances. */
    private static long perft(Tabuleiro t, int profundidade) {
        if (profundidade == 0) {
            return 1;
        }
        long total = 0;
        for (Lance lance : GeradorLances.legais(t)) {
            total += perft(t.aplicar(lance), profundidade - 1);
        }
        return total;
    }

    @Test
    void posicaoInicial() {
        Tabuleiro t = Tabuleiro.posicaoInicial();
        assertEquals(20, perft(t, 1));
        assertEquals(400, perft(t, 2));
        assertEquals(8_902, perft(t, 3));
        assertEquals(197_281, perft(t, 4));
    }

    @Test
    void fenDaPosicaoInicialIgualAoPosicaoInicial() {
        Tabuleiro t = Tabuleiro.deFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1");
        assertEquals(197_281, perft(t, 4));
    }

    /** "Kiwipete": posição famosa, cheia de roques, en passant e cravadas. */
    @Test
    void kiwipete() {
        Tabuleiro t = Tabuleiro.deFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1");
        assertEquals(48, perft(t, 1));
        assertEquals(2_039, perft(t, 2));
        assertEquals(97_862, perft(t, 3));
    }

    /** Final de jogo com en passant "proibido" por cravada e muitos xeques descobertos. */
    @Test
    void finalComEnPassant() {
        Tabuleiro t = Tabuleiro.deFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1");
        assertEquals(14, perft(t, 1));
        assertEquals(191, perft(t, 2));
        assertEquals(2_812, perft(t, 3));
        assertEquals(43_238, perft(t, 4));
    }

    /** Posição com promoções em várias direções. */
    @Test
    void promocoes() {
        Tabuleiro t = Tabuleiro.deFen("n1n5/PPPk4/8/8/8/8/4Kppp/5N1N b - - 0 1");
        assertEquals(24, perft(t, 1));
        assertEquals(496, perft(t, 2));
        assertEquals(9_483, perft(t, 3));
    }

    @Test
    void mateDoLouco() {
        Tabuleiro t = Tabuleiro.posicaoInicial();
        for (String texto : new String[]{"f2f3", "e7e5", "g2g4", "d8h4"}) {
            t = t.aplicar(Lance.deTexto(texto));
        }
        assertTrue(GeradorLances.emXeque(t));
        assertEquals(0, GeradorLances.legais(t).size());
    }
}