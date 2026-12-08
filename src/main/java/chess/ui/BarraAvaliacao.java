package chess.ui;

import chess.ia.Analisador;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Barra vertical que mostra quem está ganhando: a parte branca cresce quando as brancas estão melhores. */
public class BarraAvaliacao extends JPanel {

    private static final Color COR_BRANCAS = new Color(240, 240, 240);
    private static final Color COR_PRETAS = new Color(45, 45, 45);
    private static final Color COR_MEIO = new Color(128, 128, 128, 140);

    private double alvo = 0.5;          // fração da barra que deveria ser branca (0 a 1)
    private double mostrada = 0.5;      // fração que está desenhada agora (vai "andando" até o alvo)
    private String texto = "0,0";
    private boolean invertida = false;  // true = brancas em cima (quando o tabuleiro está virado)

    private final Timer animacao = new Timer(15, e -> passoDaAnimacao());

    public BarraAvaliacao() {
        setPreferredSize(new Dimension(30, 560));
        setToolTipText("Avaliação: + brancas melhores, - pretas melhores, # = mate forçado");
    }

    /** Recebe a nota em centipeões, do ponto de vista das brancas. */
    public void setAvaliacao(int nota) {
        if (Analisador.ehMate(nota)) {
            alvo = (nota > 0) ? 1.0 : 0.0;
            int lances = Analisador.lancesAteMate(nota);
            texto = (lances == 0) ? "#" : "#" + lances;
        } else {
            alvo = 1.0 / (1.0 + Math.exp(-nota / 250.0));     // sigmoide: curva em "S"
            texto = String.format("%+.1f", nota / 100.0);       // "+1,3" (vírgula, pois o Java usa o idioma do PC)
            if (Math.abs(nota) < 5) {
                texto = "0,0";                                  // evita um "-0,0" esquisito
            }
        }
        animacao.restart();
    }

    /** Quando o tabuleiro vira, a barra vira junto: o lado de baixo é sempre o seu. */
    public void setInvertida(boolean invertida) {
        if (this.invertida != invertida) {
            this.invertida = invertida;
            repaint();
        }
    }

    /** A cada quadro, anda 15% do caminho que falta: rápido no começo e devagar no fim. */
    private void passoDaAnimacao() {
        mostrada += (alvo - mostrada) * 0.15;
        if (Math.abs(alvo - mostrada) < 0.001) {
            mostrada = alvo;
            animacao.stop();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int largura = getWidth();
        int altura = Math.min(getHeight(), getParent().getHeight());
        int alturaBrancas = (int) Math.round(altura * mostrada);

        // Fundo preto, e a parte branca por cima (embaixo, ou em cima se estiver invertida)
        g.setColor(COR_PRETAS);
        g.fillRect(0, 0, largura, altura);
        g.setColor(COR_BRANCAS);
        if (invertida) {
            g.fillRect(0, 0, largura, alturaBrancas);
        } else {
            g.fillRect(0, altura - alturaBrancas, largura, alturaBrancas);
        }

        // Risquinho no meio: a marca do "empate"
        g.setColor(COR_MEIO);
        g.drawLine(0, altura / 2, largura, altura / 2);

        // O número fica na ponta de quem está ganhando, com a cor do outro lado para dar contraste
        boolean brancasNaFrente = alvo >= 0.5;
        boolean textoEmbaixo = brancasNaFrente != invertida;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        FontMetrics fm = g.getFontMetrics();
        int x = (largura - fm.stringWidth(texto)) / 2;
        int y = textoEmbaixo ? altura - 6 : fm.getAscent() + 4;
        g.setColor(brancasNaFrente ? COR_PRETAS : COR_BRANCAS);
        g.drawString(texto, x, y);
    }
}