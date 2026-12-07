package chess.ia;

import chess.modelo.Cor;
import chess.modelo.Tabuleiro;

/**
 * Dá uma nota para uma posição, do ponto de vista de "minhaCor".
 * Positivo = bom para mim. Negativo = bom para o adversário.
 * É aqui que mora a "personalidade" de cada IA.
 */
public interface Avaliador {

    int avaliar(Tabuleiro tabuleiro, Cor minhaCor);

    /** Nome da personalidade. Ex.: AvaliadorAgressivo -> "Agressivo". */
    default String nome() {
        return getClass().getSimpleName().replace("Avaliador", "");
    }
}