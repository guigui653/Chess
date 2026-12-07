package chess.modelo;

/**
 * Um lance: casa de origem, casa de destino e, só na promoção, a peça escolhida.
 * Em lances normais, "promocao" é null.
 */
public record Lance(int de, int para, TipoPeca promocao) {

    /** Construtor curto para lances normais (sem promoção). */
    public Lance(int de, int para) {
        this(de, para, null);
    }

    /** Cria um lance a partir de texto. Ex.: "e2e4" ou, com promoção, "e7e8d" (d = dama). */
    public static Lance deTexto(String texto) {
        int de = Tabuleiro.casaPorNome(texto.substring(0, 2));
        int para = Tabuleiro.casaPorNome(texto.substring(2, 4));
        TipoPeca promocao = null;
        if (texto.length() == 5) {
            promocao = switch (texto.charAt(4)) {
                case 'd' -> TipoPeca.DAMA;
                case 't' -> TipoPeca.TORRE;
                case 'b' -> TipoPeca.BISPO;
                case 'c' -> TipoPeca.CAVALO;
                default -> throw new IllegalArgumentException("Promoção inválida: " + texto);
            };
        }
        return new Lance(de, para, promocao);
    }

    @Override
    public String toString() {
        String texto = Tabuleiro.nomeCasa(de) + Tabuleiro.nomeCasa(para);
        if (promocao != null) {
            texto += promocao.getLetra().toLowerCase();
        }
        return texto;
    }
}