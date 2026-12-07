package chess.modelo;

public record Peca(TipoPeca tipo, Cor cor) {

    /** Letra maiúscula para brancas, minúscula para pretas. Ex.: "C" = cavalo branco, "c" = cavalo preto. */
    public String simbolo() {
        if (cor == Cor.BRANCO) {
            return tipo.getLetra();
        }
        return tipo.getLetra().toLowerCase();
    }
}