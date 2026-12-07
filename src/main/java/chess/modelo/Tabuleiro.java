package chess.modelo;

public class Tabuleiro {

    private final Peca[] casas = new Peca[64];
    private Cor vez = Cor.BRANCO;

    // "Memória" da partida, necessária para os lances especiais
    private boolean roqueCurtoBranco = true;   // rei e torre de h1 nunca se mexeram
    private boolean roqueLongoBranco = true;   // rei e torre de a1 nunca se mexeram
    private boolean roqueCurtoPreto = true;    // rei e torre de h8 nunca se mexeram
    private boolean roqueLongoPreto = true;    // rei e torre de a8 nunca se mexeram
    private int enPassant = -1;                // casa "pulada" por um peão no último lance; -1 = nenhuma
    private int meiosLancesSemProgresso = 0;   // para a regra dos 50 lances

    /** Privado: tabuleiros só são criados por posicaoInicial(), deFen() ou por cópia. */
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

    /**
     * Cria um tabuleiro a partir de um texto FEN (formato padrão internacional).
     * Ex.: "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
     */
    public static Tabuleiro deFen(String fen) {
        String[] partes = fen.trim().split(" ");
        Tabuleiro t = new Tabuleiro();

        // Parte 1: as peças, da linha 8 (índice 7) até a linha 1 (índice 0)
        String[] linhas = partes[0].split("/");
        for (int i = 0; i < 8; i++) {
            int lin = 7 - i;
            int col = 0;
            for (char c : linhas[i].toCharArray()) {
                if (Character.isDigit(c)) {
                    col += c - '0';                       // pula casas vazias
                } else {
                    Cor cor = Character.isUpperCase(c) ? Cor.BRANCO : Cor.PRETO;
                    TipoPeca tipo = switch (Character.toLowerCase(c)) {
                        case 'p' -> TipoPeca.PEAO;
                        case 'n' -> TipoPeca.CAVALO;
                        case 'b' -> TipoPeca.BISPO;
                        case 'r' -> TipoPeca.TORRE;
                        case 'q' -> TipoPeca.DAMA;
                        case 'k' -> TipoPeca.REI;
                        default -> throw new IllegalArgumentException("Peça inválida no FEN: " + c);
                    };
                    t.casas[casa(col, lin)] = new Peca(tipo, cor);
                    col++;
                }
            }
        }

        // Parte 2: de quem é a vez
        t.vez = partes[1].equals("b") ? Cor.PRETO : Cor.BRANCO;

        // Parte 3: direitos de roque
        String roques = partes[2];
        t.roqueCurtoBranco = roques.contains("K");
        t.roqueLongoBranco = roques.contains("Q");
        t.roqueCurtoPreto = roques.contains("k");
        t.roqueLongoPreto = roques.contains("q");

        // Parte 4: casa de en passant
        t.enPassant = partes[3].equals("-") ? -1 : casaPorNome(partes[3]);

        // Parte 5 (opcional): contador da regra dos 50 lances
        if (partes.length > 4) {
            t.meiosLancesSemProgresso = Integer.parseInt(partes[4]);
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

    /** Casa onde um peão pode capturar "en passant" agora, ou -1. */
    public int getEnPassant() {
        return enPassant;
    }

    public boolean podeRoqueCurto(Cor cor) {
        return cor == Cor.BRANCO ? roqueCurtoBranco : roqueCurtoPreto;
    }

    public boolean podeRoqueLongo(Cor cor) {
        return cor == Cor.BRANCO ? roqueLongoBranco : roqueLongoPreto;
    }

    /** Meios-lances seguidos sem captura e sem movimento de peão (100 = empate). */
    public int getMeiosLancesSemProgresso() {
        return meiosLancesSemProgresso;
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

    /**
     * "Impressão digital" da posição: duas posições são iguais se as peças, a vez,
     * os direitos de roque e o en passant forem iguais. Usado na repetição tripla.
     */
    public String chavePosicao() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 64; i++) {
            sb.append(casas[i] == null ? "." : casas[i].simbolo());
        }
        sb.append(vez == Cor.BRANCO ? 'w' : 'b');
        sb.append(roqueCurtoBranco ? 'K' : '-');
        sb.append(roqueLongoBranco ? 'Q' : '-');
        sb.append(roqueCurtoPreto ? 'k' : '-');
        sb.append(roqueLongoPreto ? 'q' : '-');
        sb.append(enPassant);
        return sb.toString();
    }

    // ================= Jogadas =================

    /** Devolve um NOVO tabuleiro com o lance aplicado. Este aqui não muda. */
    public Tabuleiro aplicar(Lance lance) {
        Tabuleiro novo = copia();
        int de = lance.de();
        int para = lance.para();
        Peca peca = casas[de];

        // 0) Regra dos 50 lances: zera se houve captura ou movimento de peão
        boolean houveProgresso = peca.tipo() == TipoPeca.PEAO || casas[para] != null;
        novo.meiosLancesSemProgresso = houveProgresso ? 0 : meiosLancesSemProgresso + 1;

        // 1) Movimento básico (captura o que estiver no destino)
        novo.casas[para] = peca;
        novo.casas[de] = null;

        if (peca.tipo() == TipoPeca.PEAO) {
            // 2) En passant: o peão capturado está ATRÁS da casa de destino
            if (para == enPassant) {
                int casaDoCapturado = para - 8 * peca.cor().direcaoPeao();
                novo.casas[casaDoCapturado] = null;
            }
            // 3) Promoção: chegou na última fileira
            int ultimaLinha = (peca.cor() == Cor.BRANCO) ? 7 : 0;
            if (linha(para) == ultimaLinha) {
                TipoPeca escolhida = (lance.promocao() != null) ? lance.promocao() : TipoPeca.DAMA;
                novo.casas[para] = new Peca(escolhida, peca.cor());
            }
        }

        // 4) Roque: o rei andou duas casas, então a torre pula pro outro lado
        if (peca.tipo() == TipoPeca.REI && Math.abs(coluna(para) - coluna(de)) == 2) {
            int lin = linha(de);
            if (coluna(para) == 6) {                       // roque curto: torre h -> f
                novo.casas[casa(5, lin)] = novo.casas[casa(7, lin)];
                novo.casas[casa(7, lin)] = null;
            } else {                                       // roque longo: torre a -> d
                novo.casas[casa(3, lin)] = novo.casas[casa(0, lin)];
                novo.casas[casa(0, lin)] = null;
            }
        }

        // 5) Atualiza a "memória" do en passant: só vale no lance seguinte
        boolean andouDuas = peca.tipo() == TipoPeca.PEAO && Math.abs(para - de) == 16;
        novo.enPassant = andouDuas ? (de + para) / 2 : -1;

        // 6) Direitos de roque: perdidos se o rei ou a torre saem do lugar (ou a torre é capturada)
        if (peca.tipo() == TipoPeca.REI) {
            if (peca.cor() == Cor.BRANCO) {
                novo.roqueCurtoBranco = false;
                novo.roqueLongoBranco = false;
            } else {
                novo.roqueCurtoPreto = false;
                novo.roqueLongoPreto = false;
            }
        }
        for (int c : new int[]{de, para}) {
            if (c == casa(0, 0)) novo.roqueLongoBranco = false;   // a1
            if (c == casa(7, 0)) novo.roqueCurtoBranco = false;   // h1
            if (c == casa(0, 7)) novo.roqueLongoPreto = false;    // a8
            if (c == casa(7, 7)) novo.roqueCurtoPreto = false;    // h8
        }

        novo.vez = vez.oposta();
        return novo;
    }

    private Tabuleiro copia() {
        Tabuleiro t = new Tabuleiro();
        System.arraycopy(casas, 0, t.casas, 0, 64);
        t.vez = vez;
        t.roqueCurtoBranco = roqueCurtoBranco;
        t.roqueLongoBranco = roqueLongoBranco;
        t.roqueCurtoPreto = roqueCurtoPreto;
        t.roqueLongoPreto = roqueLongoPreto;
        t.enPassant = enPassant;
        t.meiosLancesSemProgresso = meiosLancesSemProgresso;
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