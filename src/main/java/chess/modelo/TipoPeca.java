package chess.modelo;

public enum TipoPeca {
    PEAO(100, "P"),
    CAVALO(320, "C"),
    BISPO(330, "B"),
    TORRE(500, "T"),
    DAMA(900, "D"),
    REI(0, "R");

    private final int valor;
    private final String letra;

    TipoPeca(int valor, String letra) {
        this.valor = valor;
        this.letra = letra;
    }

    public int getValor() {
        return valor;
    }

    public String getLetra() {
        return letra;
    }
}