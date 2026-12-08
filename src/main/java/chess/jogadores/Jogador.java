package chess.jogadores;

import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

/** Qualquer coisa que saiba escolher um lance: um humano, uma IA... */
public interface Jogador {

    Lance escolherLance(Tabuleiro tabuleiro);

    String nome();

    /**
     * Avisa quanto tempo o jogador tem no relógio, logo antes de pedir o lance.
     * @param restanteMs tempo restante em milissegundos, ou -1 se a partida não tem relógio
     */
    default void informarTempo(long restanteMs) {
        // Por padrão, ignora: humanos olham o relógio na tela, e as IAs simples não ligam para o tempo
    }
}