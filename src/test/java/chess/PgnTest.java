package chess;

import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Tabuleiro;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PgnTest {

    /** A "Partida da Ópera": Paul Morphy contra o Duque de Brunswick e o Conde Isouard, Paris, 1858. */
    private static final String PARTIDA_DA_OPERA = """
            [Event "Paris"]
            [Site "Paris FRA"]
            [Date "1858.??.??"]
            [Round "?"]
            [White "Paul Morphy"]
            [Black "Duke Karl / Count Isouard"]
            [Result "1-0"]

            1. e4 e5 2. Nf3 d6 3. d4 Bg4 4. dxe5 Bxf3 5. Qxf3 dxe5 6. Bc4 Nf6 7. Qb3 Qe7
            8. Nc3 c6 9. Bg5 b5 10. Nxb5 cxb5 11. Bxb5+ Nbd7 12. O-O-O Rd8 13. Rxd7 Rxd7
            14. Rd1 Qe6 15. Bxd7+ Nxd7 16. Qb8+ Nxb8 17. Rd8# 1-0
            """;

    /** Aplica todos os lances e devolve a posição final. */
    private static Tabuleiro posicaoFinal(Pgn.PartidaCarregada p) {
        Tabuleiro t = p.posicaoInicial();
        for (Lance l : p.lances()) {
            t = t.aplicar(l);
        }
        return t;
    }

    @Test
    void lePartidaDaOpera() {
        Pgn.PartidaCarregada p = Pgn.ler(PARTIDA_DA_OPERA);

        assertEquals("Paul Morphy", p.tags().get("White"));
        assertEquals("1-0", p.resultado());
        assertEquals(33, p.lances().size());           // 17 lances das brancas + 16 das pretas

        Tabuleiro fim = posicaoFinal(p);
        assertTrue(GeradorLances.emXeque(fim));
        assertTrue(GeradorLances.legais(fim).isEmpty()); // termina em xeque-mate
    }

    @Test
    void ignoraComentariosVariantesEAnotacoes() {
        String texto = """
                [White "A"]
                [Black "B"]

                1. e4 { melhor lance! } e5 2. Nf3 (2. Bc4 Nf6 (2... Bc5) 3. d3) Nc6?! 3. Bb5 $1 a6 *
                """;
        Pgn.PartidaCarregada p = Pgn.ler(texto);
        assertEquals(6, p.lances().size());
        assertEquals("*", p.resultado());
    }

    @Test
    void aceitaRoqueComZerosEPromocaoSemIgual() {
        String texto = "1. e4 e5 2. Nf3 Nc6 3. Bc4 Bc5 4. 0-0 Nf6 *";
        Pgn.PartidaCarregada p = Pgn.ler(texto);
        assertEquals(8, p.lances().size());

        Tabuleiro t = Tabuleiro.deFen("8/P7/8/8/8/8/8/k6K w - - 0 1");
        Pgn.PartidaCarregada promo = Pgn.ler("[FEN \"8/P7/8/8/8/8/8/k6K w - - 0 1\"]\n\n1. a8Q+ *");
        assertEquals(1, promo.lances().size());
        assertEquals("a7a8d", promo.lances().get(0).toString());   // virou dama mesmo sem o "="
    }

    @Test
    void lanceImpossivelDaErro() {
        // Na posição inicial, nenhum cavalo alcança e5
        assertThrows(IllegalArgumentException.class, () -> Pgn.ler("1. Ne5 *"));
    }
}
