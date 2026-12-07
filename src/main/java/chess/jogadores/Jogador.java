package chess.jogadores;

import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

/**
 * Qualquer um que saiba escolher um lance: pessoa ou IA.
 * O jogo só conversa com esta interface, sem saber quem está do outro lado.
 */
public interface Jogador {

    /** Recebe a posição atual e devolve o lance escolhido (sempre um lance legal). */
    Lance escolherLance(Tabuleiro tabuleiro);

    /** Nome para mostrar na tela. */
    String nome();
}