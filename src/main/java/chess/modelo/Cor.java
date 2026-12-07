package chess.modelo;

public enum Cor {
    BRANCO,
    PRETO;

    /** Retorna a cor adversária. */
    public Cor oposta() {
        if (this == BRANCO) {
            return PRETO;
        }
        return BRANCO;
    }
}