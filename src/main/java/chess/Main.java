package chess;

import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

public class Main {
    public static void main(String[] args) {
        System.out.println("===== ROQUE =====");
        jogar("e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "g8f6", "e1g1");

        System.out.println("\n===== EN PASSANT =====");
        jogar("e2e4", "a7a6", "e4e5", "d7d5", "e5d6");

        System.out.println("\n===== PROMOÇÃO =====");
        jogar("a2a4", "b7b5", "a4b5", "a7a6", "b5a6", "c8b7", "a6b7", "b8c6", "b7a8d");
    }

    /** Joga uma sequência de lances, conferindo se cada um é legal, e imprime o resultado. */
    private static void jogar(String... lances) {
        Tabuleiro t = Tabuleiro.posicaoInicial();
        for (String texto : lances) {
            Lance lance = Lance.deTexto(texto);
            if (!GeradorLances.legais(t).contains(lance)) {
                System.out.println("ILEGAL: " + texto);
                return;
            }
            t = t.aplicar(lance);
        }
        t.imprimir();
    }
}