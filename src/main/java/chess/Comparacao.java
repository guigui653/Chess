package chess;

import chess.ia.AvaliadorMaterial;
import chess.ia.IAAlfaBeta;
import chess.ia.IAMinimax;
import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

/** Experimento: mesma posição, mesma profundidade. Quantas posições cada IA precisa olhar? */
public class Comparacao {
    public static void main(String[] args) {
        // Uma posição de meio de jogo, com bastante coisa acontecendo
        Tabuleiro t = Tabuleiro.posicaoInicial();
        for (String texto : new String[]{"e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "g8f6"}) {
            t = t.aplicar(Lance.deTexto(texto));
        }
        t.imprimir();

        for (int prof = 2; prof <= 4; prof++) {
            System.out.println("\n===== Profundidade " + prof + " =====");
            new IAMinimax(new AvaliadorMaterial(), prof).escolherLance(t);
            new IAAlfaBeta(new AvaliadorMaterial(), prof, false).escolherLance(t);
        }
    }
}