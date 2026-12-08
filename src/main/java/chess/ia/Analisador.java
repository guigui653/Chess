package chess.ia;

import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

import java.util.List;

/**
 * Responde "quem está ganhando?" numa posição, em centipeões (100 = um peão),
 * sempre do ponto de vista das BRANCAS: positivo = brancas melhores.
 */
public final class Analisador {

    public static final int MATE = 1_000_000;
    private static final int LIMITE_MATE = MATE - 1000;    // notas acima disso significam "mate forçado"

    private final Avaliador avaliador;
    private final int profundidade;

    public Analisador(Avaliador avaliador, int profundidade) {
        this.avaliador = avaliador;
        this.profundidade = profundidade;
    }

    /** A nota da posição, do ponto de vista das brancas. */
    public int avaliar(Tabuleiro t) {
        int nota = negamax(t, profundidade, -MATE - 1, MATE + 1, 0);
        return (t.getVez() == Cor.BRANCO) ? nota : -nota;   // negamax devolve do ponto de vista de quem joga
    }

    /** A nota é um mate forçado? */
    public static boolean ehMate(int nota) {
        return Math.abs(nota) >= LIMITE_MATE;
    }

    /** Em quantos lances (de um lado só) sai o mate. 0 = já é mate no tabuleiro. */
    public static int lancesAteMate(int nota) {
        int meiosLances = MATE - Math.abs(nota);
        return (meiosLances + 1) / 2;
    }

    // ================= A busca =================

    /**
     * Negamax: a mesma ideia do minimax, mas sempre do ponto de vista de quem vai jogar.
     * "O que é bom para mim é ruim para você": por isso a nota do filho entra com o sinal trocado.
     */
    private int negamax(Tabuleiro t, int prof, int alfa, int beta, int distancia) {
        if (Thread.currentThread().isInterrupted()) {
            return 0;                       // alguém cancelou: a resposta será jogada fora mesmo
        }
        List<Lance> lances = GeradorLances.legais(t);
        if (lances.isEmpty()) {
            // Levar mate é péssimo; quanto mais longe, menos péssimo (preferimos o mate mais rápido)
            return GeradorLances.emXeque(t) ? -(MATE - distancia) : 0;
        }
        if (prof == 0) {
            return quiescencia(t, lances, alfa, beta);
        }
        for (Lance lance : lances) {
            int nota = -negamax(t.aplicar(lance), prof - 1, -beta, -alfa, distancia + 1);
            if (nota >= beta) {
                return nota;                // corte beta: o adversário nunca deixaria chegar aqui
            }
            alfa = Math.max(alfa, nota);
        }
        return alfa;
    }

    /** Continua só com capturas e promoções, até a posição "acalmar". */
    private int quiescencia(Tabuleiro t, List<Lance> lances, int alfa, int beta) {
        int parado = avaliador.avaliar(t, t.getVez());    // "e se eu não capturar nada?"
        if (parado >= beta) {
            return parado;
        }
        alfa = Math.max(alfa, parado);

        for (Lance lance : lances) {
            boolean tatico = t.get(lance.para()) != null || lance.promocao() != null;
            if (!tatico) {
                continue;
            }
            Tabuleiro depois = t.aplicar(lance);
            List<Lance> respostas = GeradorLances.legais(depois);
            int nota;
            if (respostas.isEmpty()) {
                nota = GeradorLances.emXeque(depois) ? MATE : 0;   // capturei e dei mate (ou afoguei)
            } else {
                nota = -quiescencia(depois, respostas, -beta, -alfa);
            }
            if (nota >= beta) {
                return nota;
            }
            alfa = Math.max(alfa, nota);
        }
        return alfa;
    }
}