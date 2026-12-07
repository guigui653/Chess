package chess.modelo;

public class Tabuleiro {

    private final Peca[] casas = new Peca[64];
    private Cor vez = Cor.BRANCO;

    /** Privado: tabuleiros só são criados por posicaoInicial() ou por cópia. */
    private Tabuleiro() {
    }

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

    /** Ex.: "e2" -> 12 */
    public static int casaPorNome(String nome) {
        int coluna = nome.charAt(0) - 'a';
        int linha = nome.charAt(1) - '1';
        return casa(coluna, linha);
    }

    /** A coordenada existe no tabuleiro? */
    public static boolean dentro(int coluna, int linha) {
        return coluna >= 0 && coluna < 8 && linha >= 0 && linha < 8;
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

    /** Em qual casa está o rei desta cor? */
    public int casaDoRei(Cor cor) {
        for (int i = 0; i < 64; i++) {
            Peca p = casas[i];
            if (p != null && p.tipo() == TipoPeca.REI && p.cor() == cor) {
                return i;
            }
        }
        throw new IllegalStateException("Não existe rei " + cor + " no tabuleiro!");
    }

    // ================= Jogadas =================

    /** Devolve um NOVO tabuleiro com o lance aplicado. Este aqui não muda. */
    public Tabuleiro aplicar(Lance lance) {
        Tabuleiro novo = copia();
        novo.casas[lance.para()] = novo.casas[lance.de()]; // peça vai pro destino (captura o que estiver lá)
        novo.casas[lance.de()] = null;                     // origem fica vazia
        novo.vez = vez.oposta();                           // passa a vez
        return novo;
    }

    private Tabuleiro copia() {
        Tabuleiro t = new Tabuleiro();
        System.arraycopy(casas, 0, t.casas, 0, 64);
        t.vez = vez;
        return t;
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