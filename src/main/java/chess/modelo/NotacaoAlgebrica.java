package chess.modelo;

/**
 * Converte um lance para a notação algébrica curta (SAN), usada em livros, torneios e no PGN.
 * Ex.: g1f3 -> "Nf3" (inglês) ou "Cf3" (português).
 */
public final class NotacaoAlgebrica {

    private NotacaoAlgebrica() {
    }

    /**
     * @param antes     a posição ANTES do lance
     * @param lance     o lance (precisa ser legal nessa posição)
     * @param portugues true = letras em português (C, B, T, D, R); false = inglês (N, B, R, Q, K)
     */
    public static String san(Tabuleiro antes, Lance lance, boolean portugues) {
        Peca peca = antes.get(lance.de());
        String texto;

        boolean roque = peca.tipo() == TipoPeca.REI
                && Math.abs(Tabuleiro.coluna(lance.para()) - Tabuleiro.coluna(lance.de())) == 2;

        if (roque) {
            texto = (Tabuleiro.coluna(lance.para()) == 6) ? "O-O" : "O-O-O";
        } else {
            boolean captura = antes.get(lance.para()) != null
                    || (peca.tipo() == TipoPeca.PEAO && lance.para() == antes.getEnPassant());

            StringBuilder sb = new StringBuilder();
            if (peca.tipo() == TipoPeca.PEAO) {
                if (captura) {
                    sb.append(letraColuna(lance.de()));        // peão capturando: "exd5"
                }
            } else {
                sb.append(letra(peca.tipo(), portugues));       // "N", "B", ...
                sb.append(desambiguacao(antes, lance, peca));   // "a" em "Nab3", se precisar
            }
            if (captura) {
                sb.append('x');
            }
            sb.append(Tabuleiro.nomeCasa(lance.para()));
            if (lance.promocao() != null) {
                sb.append('=').append(letra(lance.promocao(), portugues));
            }
            texto = sb.toString();
        }

        // Xeque (+) ou mate (#): olha a posição DEPOIS do lance
        Tabuleiro depois = antes.aplicar(lance);
        if (GeradorLances.emXeque(depois)) {
            texto += GeradorLances.legais(depois).isEmpty() ? "#" : "+";
        }
        return texto;
    }

    /** Se outra peça do mesmo tipo também pode ir para o mesmo destino, diz qual foi. */
    private static String desambiguacao(Tabuleiro antes, Lance lance, Peca peca) {
        boolean ambiguo = false;
        boolean mesmaColuna = false;
        boolean mesmaLinha = false;

        for (Lance outro : GeradorLances.legais(antes)) {
            if (outro.para() != lance.para() || outro.de() == lance.de()) {
                continue;                                       // destino diferente, ou é o próprio lance
            }
            if (antes.get(outro.de()).tipo() != peca.tipo()) {
                continue;                                       // outra peça de tipo diferente: não confunde
            }
            ambiguo = true;
            if (Tabuleiro.coluna(outro.de()) == Tabuleiro.coluna(lance.de())) mesmaColuna = true;
            if (Tabuleiro.linha(outro.de()) == Tabuleiro.linha(lance.de())) mesmaLinha = true;
        }

        if (!ambiguo) return "";                                                // "Nf3"
        if (!mesmaColuna) return String.valueOf(letraColuna(lance.de()));       // "Nab3"
        if (!mesmaLinha) return String.valueOf(Tabuleiro.linha(lance.de()) + 1); // "R1a3"
        return Tabuleiro.nomeCasa(lance.de());                                  // "Qh4e1"
    }

    private static char letraColuna(int casa) {
        return (char) ('a' + Tabuleiro.coluna(casa));
    }

    private static String letra(TipoPeca tipo, boolean portugues) {
        if (portugues) {
            return tipo.getLetra();     // C, B, T, D, R (definidas lá no passo 8!)
        }
        return switch (tipo) {
            case CAVALO -> "N";
            case BISPO -> "B";
            case TORRE -> "R";
            case DAMA -> "Q";
            case REI -> "K";
            case PEAO -> "";
        };
    }
}