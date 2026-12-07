package chess;

import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

public class Main {
    public static void main(String[] args) {
        Tabuleiro t = Tabuleiro.posicaoInicial();
        System.out.println("Início: " + GeradorLances.legais(t).size() + " lances legais");

        // Mate do Louco: as brancas jogam muito mal e levam mate em 2 lances
        String[] partida = {"f2f3", "e7e5", "g2g4", "d8h4"};
        for (String texto : partida) {
            t = t.aplicar(Lance.deTexto(texto));
        }

        t.imprimir();
        int quantos = GeradorLances.legais(t).size();
        boolean xeque = GeradorLances.emXeque(t);
        System.out.println("Em xeque? " + xeque);
        System.out.println("Lances legais: " + quantos);

        if (quantos == 0 && xeque) {
            System.out.println("XEQUE-MATE! Vitória das " + t.getVez().oposta());
        } else if (quantos == 0) {
            System.out.println("Afogamento: empate.");
        }
    }
}