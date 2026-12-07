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

    /** Não faz sentido criar objetos desta classe: ela só tem métodos static. */
    private GeradorLances() {
    }

    /** Todos os lances possíveis para quem tem a vez. */
    public static List<Lance> gerar(Tabuleiro t) {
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
                case REI    -> saltar(t, casa, TODAS, lances);
                case BISPO  -> deslizar(t, casa, DIAGONAIS, lances);
                case TORRE  -> deslizar(t, casa, RETAS, lances);
                case DAMA   -> deslizar(t, casa, TODAS, lances);
            }
        }
        return lances;
    }

    /** Peão: anda pra frente, 2 casas no início, captura na diagonal. */
    private static void peao(Tabuleiro t, int origem, List<Lance> lances) {
        Cor minhaCor = t.get(origem).cor();
        int dir = minhaCor.direcaoPeao();
        int col = Tabuleiro.coluna(origem);
        int lin = Tabuleiro.linha(origem);
        int linhaInicial = (minhaCor == Cor.BRANCO) ? 1 : 6;

        // Regras 1 e 2: andar pra frente (só em casas vazias)
        int linhaFrente = lin + dir;
        if (Tabuleiro.dentro(col, linhaFrente)) {
            int frente = Tabuleiro.casa(col, linhaFrente);
            if (t.get(frente) == null) {
                lances.add(new Lance(origem, frente));

                int duasFrente = Tabuleiro.casa(col, lin + 2 * dir);
                if (lin == linhaInicial && t.get(duasFrente) == null) {
                    lances.add(new Lance(origem, duasFrente));
                }
            }
        }

        // Regra 3: capturar na diagonal (esquerda e direita)
        for (int lado : new int[]{-1, 1}) {
            int c = col + lado;
            int l = lin + dir;
            if (!Tabuleiro.dentro(c, l)) {
                continue;
            }
            int destino = Tabuleiro.casa(c, l);
            Peca alvo = t.get(destino);
            if (alvo != null && alvo.cor() != minhaCor) {
                lances.add(new Lance(origem, destino));
            }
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