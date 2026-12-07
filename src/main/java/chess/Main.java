package chess;

import chess.ia.AvaliadorAgressivo;
import chess.ia.AvaliadorDefensivo;
import chess.ia.AvaliadorMaterial;
import chess.ia.IAAleatoria;
import chess.ia.IAAlfaBeta;
import chess.ia.IAGananciosa;
import chess.ia.IAMinimax;
import chess.jogadores.Jogador;
import chess.jogadores.JogadorTerminal;
import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

public class Main {
    public static void main(String[] args) {
        // ===== Escolha aqui quem joga! =====
        Jogador brancas = new IAAlfaBeta(new AvaliadorAgressivo(), 4);
        Jogador pretas = new IAAlfaBeta(new AvaliadorDefensivo(), 4);

        Tabuleiro t = Tabuleiro.posicaoInicial();
        int numeroLance = 1;

        while (true) {
            t.imprimir();

            // Fim de jogo?
            if (GeradorLances.legais(t).isEmpty()) {
                if (GeradorLances.emXeque(t)) {
                    Cor vencedora = t.getVez().oposta();
                    System.out.println("XEQUE-MATE! Vitória das " + vencedora
                            + " (" + (vencedora == Cor.BRANCO ? "Agressiva" : "Defensiva") + ")");
                } else {
                    System.out.println("Afogamento: empate!");
                }
                break;
            }
            if (numeroLance > 200) {
                System.out.println("Limite de 200 lances: empate.");
                break;
            }

            if (GeradorLances.emXeque(t)) {
                System.out.println(">>> XEQUE! <<<");
            }

            // Quem joga agora? A partida não sabe (nem precisa saber) se é humano ou IA!
            Jogador daVez = (t.getVez() == Cor.BRANCO) ? brancas : pretas;
            Lance lance = daVez.escolherLance(t);
            System.out.println(daVez.nome() + " (" + t.getVez() + ") jogou: " + lance + "\n");

            t = t.aplicar(lance);
            if (t.getVez() == Cor.BRANCO) {
                numeroLance++;
            }
        }
    }
}