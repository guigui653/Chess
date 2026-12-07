package chess.ui;

import chess.Partida;
import chess.ia.AvaliadorAgressivo;
import chess.ia.AvaliadorDefensivo;
import chess.ia.IAAlfaBeta;
import chess.jogadores.Jogador;
import chess.modelo.Tabuleiro;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Font;

/** A janela principal do jogo. */
public class JanelaXadrez extends JFrame {

    private final PainelTabuleiro painel = new PainelTabuleiro(Tabuleiro.posicaoInicial());
    private final JLabel status = new JLabel("Começando...");

    public JanelaXadrez() {
        super("Xadrez — Humanos e IAs");

        status.setFont(status.getFont().deriveFont(Font.BOLD, 16f));
        status.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        setLayout(new BorderLayout());
        add(painel, BorderLayout.CENTER);     // tabuleiro no meio
        add(status, BorderLayout.SOUTH);      // texto de status embaixo

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setLocationRelativeTo(null);

        iniciarPartida();
    }

    private void iniciarPartida() {
        Jogador brancas = new IAAlfaBeta(new AvaliadorAgressivo(), 3).silenciosa();
        Jogador pretas = new IAAlfaBeta(new AvaliadorDefensivo(), 3).silenciosa();

        Partida partida = new Partida(brancas, pretas, false);
        partida.setPausaEntreLancesMs(400);

        // A partida (em outra thread) avisa a cada lance; a atualização da tela vai para a EDT
        partida.setOuvinte(p -> SwingUtilities.invokeLater(() -> atualizarTela(p)));

        Thread thread = new Thread(partida::jogar);
        thread.setDaemon(true);       // não impede o programa de fechar
        thread.start();
    }

    /** Roda SEMPRE na EDT (a thread da tela). */
    private void atualizarTela(Partida p) {
        painel.setTabuleiro(p.getTabuleiro(), p.getUltimoLance());

        if (p.getMotivoDoFim() != null) {
            status.setText(p.getMotivoDoFim() + "  (" + p.getNumeroDeLances() + " lances)");
        } else {
            status.setText("Vez de: " + p.getJogadorDaVez().nome() + " — pensando...");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new JanelaXadrez().setVisible(true));
    }
}