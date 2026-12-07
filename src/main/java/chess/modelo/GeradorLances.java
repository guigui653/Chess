package chess.modelo;

import java.util.ArrayList;
import java.util.List;

/** Conhece as regras de movimento das peças. */
public class GeradorLances {

    // Cada par é {mudança na coluna, mudança na linha}
    private static final int[][] CAVALO = {
            {1, 2}, {2, 1}, {2, -1}, {1, -2}, {-1, -2}, {-2, -1}, {-2, 1}, {-1, 2}
    };
    private static final int[][] RETAS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}
    };
    private static final int[][] DIAGONAIS = {
            {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
    };
    private static final int[][] TODAS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
    };
    private static final TipoPeca[] PROMOCOES = {
            TipoPeca.DAMA, TipoPeca.TORRE, TipoPeca.BISPO, TipoPeca.CAVALO
    };

    /** Não faz sentido criar objetos desta classe: ela só tem métodos static. */
    private GeradorLances() {
    }

    // ================= Lances legais =================

    /** Lances que podem ser jogados de verdade (não deixam o próprio rei em xeque). */
    public static List<Lance> legais(Tabuleiro t) {
        Cor minhaCor = t.getVez();
        List<Lance> resultado = new ArrayList<>();

        for (Lance lance : pseudoLegais(t)) {
            Tabuleiro depois = t.aplicar(lance);                 // "e se eu jogar isso?"
            int meuRei = depois.casaDoRei(minhaCor);
            if (!estaAtacada(depois, meuRei, minhaCor.oposta())) {
                resultado.add(lance);                            // rei seguro: lance legal
            }
        }
        return resultado;
    }

    /** Quem tem a vez está em xeque? */
    public static boolean emXeque(Tabuleiro t) {
        Cor cor = t.getVez();
        return estaAtacada(t, t.casaDoRei(cor), cor.oposta());
    }

    // ================= Detecção de ataque =================

    /** A casa está sendo atacada por alguma peça da cor "atacante"? */
    public static boolean estaAtacada(Tabuleiro t, int casa, Cor atacante) {
        int col = Tabuleiro.coluna(casa);
        int lin = Tabuleiro.linha(casa);

        // Peão: ele ataca na diagonal "pra frente", então olhamos "pra trás" a partir da casa
        int linhaDoPeao = lin - atacante.direcaoPeao();
        if (temPeca(t, col - 1, linhaDoPeao, TipoPeca.PEAO, atacante)) return true;
        if (temPeca(t, col + 1, linhaDoPeao, TipoPeca.PEAO, atacante)) return true;

        // Cavalo e rei: um salto a partir da casa
        for (int[] d : CAVALO) {
            if (temPeca(t, col + d[0], lin + d[1], TipoPeca.CAVALO, atacante)) return true;
        }
        for (int[] d : TODAS) {
            if (temPeca(t, col + d[0], lin + d[1], TipoPeca.REI, atacante)) return true;
        }

        // Peças que deslizam: torre/dama nas retas, bispo/dama nas diagonais
        if (atacadaPorDeslize(t, col, lin, RETAS, TipoPeca.TORRE, atacante)) return true;
        return atacadaPorDeslize(t, col, lin, DIAGONAIS, TipoPeca.BISPO, atacante);
    }

    /** Desliza a partir da casa: a primeira peça encontrada é um atacante? */
    private static boolean atacadaPorDeslize(Tabuleiro t, int col, int lin, int[][] direcoes,
                                             TipoPeca tipo, Cor atacante) {
        for (int[] d : direcoes) {
            int c = col + d[0];
            int l = lin + d[1];
            while (Tabuleiro.dentro(c, l)) {
                Peca p = t.get(Tabuleiro.casa(c, l));
                if (p != null) {
                    boolean ehAtacante = p.cor() == atacante
                            && (p.tipo() == tipo || p.tipo() == TipoPeca.DAMA);
                    if (ehAtacante) return true;
                    break; // qualquer outra peça bloqueia esta direção
                }
                c += d[0];
                l += d[1];
            }
        }
        return false;
    }

    /** Existe uma peça deste tipo e desta cor nessa coordenada? */
    private static boolean temPeca(Tabuleiro t, int col, int lin, TipoPeca tipo, Cor cor) {
        if (!Tabuleiro.dentro(col, lin)) return false;
        Peca p = t.get(Tabuleiro.casa(col, lin));
        return p != null && p.tipo() == tipo && p.cor() == cor;
    }

    // ================= Lances pseudo-legais =================

    /** Todos os movimentos das peças, SEM checar se o rei fica em xeque. */
    private static List<Lance> pseudoLegais(Tabuleiro t) {
        List<Lance> lances = new ArrayList<>();
        Cor cor = t.getVez();

        for (int casa = 0; casa < 64; casa++) {
            Peca p = t.get(casa);
            if (p == null || p.cor() != cor) {
                continue; // casa vazia ou peça do adversário: pula
            }
            switch (p.tipo()) {
                case PEAO   -> peao(t, casa, lances);
                case CAVALO -> saltar(t, casa, CAVALO, lances);
                case REI    -> {
                    saltar(t, casa, TODAS, lances);
                    roques(t, casa, lances);
                }
                case BISPO  -> deslizar(t, casa, DIAGONAIS, lances);
                case TORRE  -> deslizar(t, casa, RETAS, lances);
                case DAMA   -> deslizar(t, casa, TODAS, lances);
            }
        }
        return lances;
    }

    /** Peão: anda pra frente, 2 casas no início, captura na diagonal, en passant e promoção. */
    private static void peao(Tabuleiro t, int origem, List<Lance> lances) {
        Cor minhaCor = t.get(origem).cor();
        int dir = minhaCor.direcaoPeao();
        int col = Tabuleiro.coluna(origem);
        int lin = Tabuleiro.linha(origem);
        int linhaInicial = (minhaCor == Cor.BRANCO) ? 1 : 6;

        // Andar pra frente (só em casas vazias)
        int linhaFrente = lin + dir;
        if (Tabuleiro.dentro(col, linhaFrente)) {
            int frente = Tabuleiro.casa(col, linhaFrente);
            if (t.get(frente) == null) {
                adicionarLancePeao(origem, frente, lances);

                int duasFrente = Tabuleiro.casa(col, lin + 2 * dir);
                if (lin == linhaInicial && t.get(duasFrente) == null) {
                    lances.add(new Lance(origem, duasFrente));
                }
            }
        }

        // Capturar na diagonal (esquerda e direita)
        for (int lado : new int[]{-1, 1}) {
            int c = col + lado;
            int l = lin + dir;
            if (!Tabuleiro.dentro(c, l)) {
                continue;
            }
            int destino = Tabuleiro.casa(c, l);
            Peca alvo = t.get(destino);
            if (alvo != null && alvo.cor() != minhaCor) {
                adicionarLancePeao(origem, destino, lances);
            } else if (destino == t.getEnPassant()) {
                lances.add(new Lance(origem, destino));   // en passant
            }
        }
    }

    /** Se o peão chega na última fileira, vira 4 lances (um para cada peça de promoção). */
    private static void adicionarLancePeao(int origem, int destino, List<Lance> lances) {
        int linhaDestino = Tabuleiro.linha(destino);
        if (linhaDestino == 0 || linhaDestino == 7) {
            for (TipoPeca tipo : PROMOCOES) {
                lances.add(new Lance(origem, destino, tipo));
            }
        } else {
            lances.add(new Lance(origem, destino));
        }
    }

    /** Roque curto e longo, se todas as condições forem atendidas. */
    private static void roques(Tabuleiro t, int casaRei, List<Lance> lances) {
        Cor cor = t.getVez();
        Cor inimigo = cor.oposta();
        int lin = (cor == Cor.BRANCO) ? 0 : 7;

        if (casaRei != Tabuleiro.casa(4, lin)) return;          // rei fora da casa original
        if (estaAtacada(t, casaRei, inimigo)) return;           // não pode rocar em xeque

        // Roque curto: f e g vazias e não atacadas
        if (t.podeRoqueCurto(cor)
                && temPeca(t, 7, lin, TipoPeca.TORRE, cor)
                && t.get(Tabuleiro.casa(5, lin)) == null
                && t.get(Tabuleiro.casa(6, lin)) == null
                && !estaAtacada(t, Tabuleiro.casa(5, lin), inimigo)
                && !estaAtacada(t, Tabuleiro.casa(6, lin), inimigo)) {
            lances.add(new Lance(casaRei, Tabuleiro.casa(6, lin)));
        }

        // Roque longo: b, c e d vazias; c e d não atacadas (b pode estar atacada!)
        if (t.podeRoqueLongo(cor)
                && temPeca(t, 0, lin, TipoPeca.TORRE, cor)
                && t.get(Tabuleiro.casa(1, lin)) == null
                && t.get(Tabuleiro.casa(2, lin)) == null
                && t.get(Tabuleiro.casa(3, lin)) == null
                && !estaAtacada(t, Tabuleiro.casa(3, lin), inimigo)
                && !estaAtacada(t, Tabuleiro.casa(2, lin), inimigo)) {
            lances.add(new Lance(casaRei, Tabuleiro.casa(2, lin)));
        }
    }

    /** Cavalo e rei: um passo em cada direção. */
    private static void saltar(Tabuleiro t, int origem, int[][] direcoes, List<Lance> lances) {
        Cor minhaCor = t.get(origem).cor();
        int col = Tabuleiro.coluna(origem);
        int lin = Tabuleiro.linha(origem);

        for (int[] d : direcoes) {
            int c = col + d[0];
            int l = lin + d[1];
            if (!Tabuleiro.dentro(c, l)) {
                continue; // saiu do tabuleiro
            }
            int destino = Tabuleiro.casa(c, l);
            Peca alvo = t.get(destino);
            if (alvo == null || alvo.cor() != minhaCor) {
                lances.add(new Lance(origem, destino)); // casa vazia ou captura
            }
        }
    }

    /** Bispo, torre e dama: andam até bater em algo. */
    private static void deslizar(Tabuleiro t, int origem, int[][] direcoes, List<Lance> lances) {
        Cor minhaCor = t.get(origem).cor();
        int col = Tabuleiro.coluna(origem);
        int lin = Tabuleiro.linha(origem);

        for (int[] d : direcoes) {
            int c = col + d[0];
            int l = lin + d[1];
            while (Tabuleiro.dentro(c, l)) {
                int destino = Tabuleiro.casa(c, l);
                Peca alvo = t.get(destino);
                if (alvo == null) {
                    lances.add(new Lance(origem, destino)); // vazia: pode ir e continuar
                } else {
                    if (alvo.cor() != minhaCor) {
                        lances.add(new Lance(origem, destino)); // inimigo: captura...
                    }
                    break; // ...e para. Não dá pra atravessar peças.
                }
                c += d[0];
                l += d[1];
            }
        }
    }
}