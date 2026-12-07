package chess;

import chess.modelo.Tabuleiro;

public class Main {
    public static void main(String[] args) {
        Tabuleiro t = Tabuleiro.posicaoInicial();
        t.imprimir();

        System.out.println();
        System.out.println("Casa 12 = " + Tabuleiro.nomeCasa(12));
        System.out.println("e2 é a casa " + Tabuleiro.casa(4, 1));
        System.out.println("Em e1 está: " + t.get(Tabuleiro.casa(4, 0)));
        System.out.println("Em e4 está: " + t.get(Tabuleiro.casa(4, 3)));
    }
}