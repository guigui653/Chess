package chess.ui;

import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** A janela principal do jogo. */
public class JanelaXadrez extends JFrame {

    public JanelaXadrez() {
        super("Xadrez — Humanos e IAs");              // título da janela

        // Por enquanto, uma posição fixa só para ver o desenho funcionando
        Tabuleiro t = Tabuleiro.posicaoInicial();
        for (String texto : new String[]{"e2e4", "e7e5", "g1f3", "b8c6", "f1c4"}) {
            t = t.aplicar(Lance.deTexto(texto));
        }

        add(new PainelTabuleiro(t));                    // coloca o painel dentro da janela
        setDefaultCloseOperation(EXIT_ON_CLOSE);        // fechar a janela encerra o programa
        pack();                                         // ajusta o tamanho ao conteúdo
        setLocationRelativeTo(null);                    // centraliza na tela
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new JanelaXadrez().setVisible(true));
    }
}