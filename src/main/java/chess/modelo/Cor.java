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

    /** Para onde os peões desta cor andam: +1 = sobe, -1 = desce. */
    public int direcaoPeao() {
        if (this == BRANCO) {
            return 1;
        }
        return -1;
    }
}