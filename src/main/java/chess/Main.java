package chess;

import chess.ia.AvaliadorAgressivo;
import chess.ia.AvaliadorDefensivo;
import chess.ia.IAAlfaBeta;
import chess.jogadores.Jogador;
import chess.jogadores.JogadorTerminal;

public class Main {
    public static void main(String[] args) {
        // ===== Escolha aqui quem joga! =====
        Jogador brancas = new IAAlfaBeta(new AvaliadorAgressivo(), 4);
        Jogador pretas = new IAAlfaBeta(new AvaliadorDefensivo(), 4);

        Partida partida = new Partida(brancas, pretas, true);
        Partida.Resultado resultado = partida.jogar();

        System.out.println("Resultado: " + resultado + " em " + partida.getNumeroDeLances() + " lances");
    }
}