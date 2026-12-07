package chess.modelo;

public record Lance(int de, int para) {

    /** Cria um lance a partir de texto. Ex.: "e2e4" */
    public static Lance deTexto(String texto) {
        int de = Tabuleiro.casaPorNome(texto.substring(0, 2));
        int para = Tabuleiro.casaPorNome(texto.substring(2, 4));
        return new Lance(de, para);
    }

    @Override
    public String toString() {
        return Tabuleiro.nomeCasa(de) + Tabuleiro.nomeCasa(para);
    }
}