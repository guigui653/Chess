package chess;

import chess.ia.AvaliadorAgressivo;
import chess.ia.AvaliadorDefensivo;
import chess.ia.IAAlfaBeta;
import chess.jogadores.Jogador;

/** Coloca duas IAs para jogar várias partidas, alternando as cores, e mostra o placar. */
public class Torneio {
    public static void main(String[] args) {
        Jogador ia1 = new IAAlfaBeta(new AvaliadorAgressivo(), 3).silenciosa();
        Jogador ia2 = new IAAlfaBeta(new AvaliadorDefensivo(), 3).silenciosa();
        int numeroDePartidas = 10;

        int vitorias1 = 0;
        int vitorias2 = 0;
        int empates = 0;

        for (int i = 1; i <= numeroDePartidas; i++) {
            // Partidas ímpares: ia1 de brancas. Pares: ia2 de brancas (justiça!)
            boolean ia1DeBrancas = (i % 2 == 1);
            Jogador brancas = ia1DeBrancas ? ia1 : ia2;
            Jogador pretas = ia1DeBrancas ? ia2 : ia1;

            Partida partida = new Partida(brancas, pretas, false);
            Partida.Resultado r = partida.jogar();

            Jogador vencedor = switch (r) {
                case VITORIA_BRANCAS -> brancas;
                case VITORIA_PRETAS -> pretas;
                case EMPATE -> null;
            };
            if (vencedor == ia1) vitorias1++;
            else if (vencedor == ia2) vitorias2++;
            else empates++;

            System.out.printf("Partida %2d: %-22s x %-22s -> %s (%d lances)%n",
                    i, brancas.nome(), pretas.nome(), partida.getMotivoDoFim(), partida.getNumeroDeLances());
        }

        System.out.println("\n========== PLACAR FINAL ==========");
        System.out.println(ia1.nome() + ": " + vitorias1 + " vitórias");
        System.out.println(ia2.nome() + ": " + vitorias2 + " vitórias");
        System.out.println("Empates: " + empates);
    }
}