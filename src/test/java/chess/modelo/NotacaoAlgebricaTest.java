package chess.modelo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NotacaoAlgebricaTest {

    /** Joga a sequência e devolve a notação de cada lance, separada por espaço. */
    private static String jogar(Tabuleiro t, boolean portugues, String... lances) {
        StringBuilder sb = new StringBuilder();
        for (String texto : lances) {
            Lance lance = Lance.deTexto(texto);
            sb.append(NotacaoAlgebrica.san(t, lance, portugues)).append(' ');
            t = t.aplicar(lance);
        }
        return sb.toString().trim();
    }

    @Test
    void mateDoPastorEmIngles() {
        String resultado = jogar(Tabuleiro.posicaoInicial(), false,
                "e2e4", "e7e5", "f1c4", "b8c6", "d1h5", "g8f6", "h5f7");
        assertEquals("e4 e5 Bc4 Nc6 Qh5 Nf6 Qxf7#", resultado);
    }

    @Test
    void mateDoPastorEmPortugues() {
        String resultado = jogar(Tabuleiro.posicaoInicial(), true,
                "e2e4", "e7e5", "f1c4", "b8c6", "d1h5", "g8f6", "h5f7");
        assertEquals("e4 e5 Bc4 Cc6 Dh5 Cf6 Dxf7#", resultado);
    }

    @Test
    void roqueEPeaoCapturando() {
        String resultado = jogar(Tabuleiro.posicaoInicial(), false,
                "e2e4", "d7d5", "e4d5", "g8f6", "g1f3", "f6d5", "f1e2", "e7e6", "e1g1");
        assertEquals("e4 d5 exd5 Nf6 Nf3 Nxd5 Be2 e6 O-O", resultado);
    }

    @Test
    void desambiguacaoPelaColuna() {
        // Cavalos em a1 e c1: os dois podem ir para b3
        Tabuleiro t = Tabuleiro.deFen("4k3/8/8/8/8/8/8/N1N1K3 w - - 0 1");
        assertEquals("Nab3", NotacaoAlgebrica.san(t, Lance.deTexto("a1b3"), false));
        assertEquals("Ncb3", NotacaoAlgebrica.san(t, Lance.deTexto("c1b3"), false));
    }

    @Test
    void desambiguacaoPelaLinha() {
        // Torres em a1 e a5 (mesma coluna!): os dois podem ir para a3
        Tabuleiro t = Tabuleiro.deFen("4k3/8/8/R7/8/8/8/R3K3 w - - 0 1");
        assertEquals("R1a3", NotacaoAlgebrica.san(t, Lance.deTexto("a1a3"), false));
        assertEquals("R5a3", NotacaoAlgebrica.san(t, Lance.deTexto("a5a3"), false));
    }

    @Test
    void promocaoComXeque() {
        // A nova dama em a8 dá xeque no rei preto em a1, pela coluna "a"
        Tabuleiro t = Tabuleiro.deFen("8/P7/8/8/8/8/8/k6K w - - 0 1");
        assertEquals("a8=Q+", NotacaoAlgebrica.san(t, Lance.deTexto("a7a8d"), false));
        assertEquals("a8=D+", NotacaoAlgebrica.san(t, Lance.deTexto("a7a8d"), true));
    }
}