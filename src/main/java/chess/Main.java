package chess;

import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        Tabuleiro t = Tabuleiro.posicaoInicial();
        List<Lance> lances = GeradorLances.gerar(t);
        System.out.println("Posição inicial: " + lances.size() + " lances -> " + lances);

        // Abrindo espaço para as peças saírem
        Tabuleiro t2 = t
                .aplicar(Lance.deTexto("e2e4"))
                .aplicar(Lance.deTexto("e7e5"));
        t2.imprimir();
        List<Lance> lances2 = GeradorLances.gerar(t2);
        System.out.println(lances2.size() + " lances -> " + lances2);
    }
}