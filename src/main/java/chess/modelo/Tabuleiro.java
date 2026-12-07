package chess.modelo;

public class Tabuleiro {

    private final Peca[] casas = new Peca[64];
    private Cor vez = Cor.BRANCO;

    // ================= Conversão de coordenadas =================

    public static int casa(int coluna, int linha) {
        return linha * 8 + coluna;
    }

    public static int coluna(int casa) {
        return casa % 8;
    }

    public static int linha(int casa) {
        return casa / 8;
    }

    /** Ex.: 12 -> "e2" */
    public static String nomeCasa(int casa) {
        char letraColuna = (char) ('a' + coluna(casa));
        int numeroLinha = linha(casa) + 1;
        return "" + letraColuna + numeroLinha;
    }

    // ================= Montagem =================

    /** Cria um tabuleiro com as peças na posição inicial do xadrez. */
    public static Tabuleiro posicaoInicial() {
        Tabuleiro t = new Tabuleiro();

        TipoPeca[] fileiraDeTras = {
                TipoPeca.TORRE, TipoPeca.CAVALO, TipoPeca.BISPO, TipoPeca.DAMA,
                TipoPeca.REI, TipoPeca.BISPO, TipoPeca.CAVALO, TipoPeca.TORRE
        };

        for (int col = 0; col < 8; col++) {
            t.casas[casa(col, 0)] = new Peca(fileiraDeTras[col], Cor.BRANCO);
            t.casas[casa(col, 1)] = new Peca(TipoPeca.PEAO, Cor.BRANCO);
            t.casas[casa(col, 6)] = new Peca(TipoPeca.PEAO, Cor.PRETO);
            t.casas[casa(col, 7)] = new Peca(fileiraDeTras[col], Cor.PRETO);
        }
        return t;
    }

    // ================= Consultas =================

    /** Peça que está na casa, ou null se estiver vazia. */
    public Peca get(int casa) {
        return casas[casa];
    }

    public Cor getVez() {
        return vez;
    }

    // ================= Exibição =================

    /** Desenha o tabuleiro em texto, com a linha 8 em cima (visão das brancas). */
    public void imprimir() {
        for (int lin = 7; lin >= 0; lin--) {
            System.out.print((lin + 1) + "  ");
            for (int col = 0; col < 8; col++) {
                Peca p = casas[casa(col, lin)];
                System.out.print(p == null ? ". " : p.simbolo() + " ");
            }
            System.out.println();
        }
        System.out.println("\n   a b c d e f g h");
        System.out.println("Vez das: " + vez);
    }
}