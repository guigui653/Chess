package chess.modelo.chess;

import chess.modelo.Cor;

public class Main {
    public static void main(String[] args) {
        Cor vez = Cor.BRANCO;
        System.out.println("Começa: " + vez);
        System.out.println("Depois: " + vez.oposta());
    }
}
