package chess.ui;

import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Peca;
import chess.modelo.Tabuleiro;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.GlyphVector;

/** Área da janela que desenha o tabuleiro e as peças. */
public class PainelTabuleiro extends JPanel {

    private static final Color CASA_CLARA = new Color(240, 217, 181);
    private static final Color CASA_ESCURA = new Color(181, 136, 99);
    private static final Color DESTAQUE_LANCE = new Color(205, 210, 106, 170);   // amarelado, semitransparente
    private static final Color DESTAQUE_XEQUE = new Color(230, 60, 60, 180);     // vermelho

    private Tabuleiro tabuleiro;
    private Lance ultimoLance;

    public PainelTabuleiro(Tabuleiro tabuleiro) {
        this.tabuleiro = tabuleiro;
        setPreferredSize(new Dimension(640, 640));   // tamanho inicial desejado
    }

    /** Troca a posição mostrada (e o lance a destacar) e pede para redesenhar. */
    public void setTabuleiro(Tabuleiro tabuleiro, Lance ultimoLance) {
        this.tabuleiro = tabuleiro;
        this.ultimoLance = ultimoLance;
        repaint();
    }

    /** Tamanho de cada casa: acompanha o tamanho da janela. */
    private int lado() {
        return Math.min(getWidth(), getHeight()) / 8;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);                    // limpa o fundo
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        desenharCasas(g);
        desenharDestaques(g);
        desenharCoordenadas(g);
        desenharPecas(g);
    }

    private void desenharCasas(Graphics2D g) {
        int lado = lado();
        for (int lin = 0; lin < 8; lin++) {
            for (int col = 0; col < 8; col++) {
                boolean clara = (col + lin) % 2 == 1;    // a1 (0+0) é escura
                g.setColor(clara ? CASA_CLARA : CASA_ESCURA);
                int x = col * lado;
                int y = (7 - lin) * lado;                // inverte: linha 8 em cima
                g.fillRect(x, y, lado, lado);
            }
        }
    }

    private void desenharDestaques(Graphics2D g) {
        if (ultimoLance != null) {
            pintarCasa(g, ultimoLance.de(), DESTAQUE_LANCE);
            pintarCasa(g, ultimoLance.para(), DESTAQUE_LANCE);
        }
        if (GeradorLances.emXeque(tabuleiro)) {
            pintarCasa(g, tabuleiro.casaDoRei(tabuleiro.getVez()), DESTAQUE_XEQUE);
        }
    }

    private void pintarCasa(Graphics2D g, int casa, Color cor) {
        int lado = lado();
        g.setColor(cor);
        g.fillRect(Tabuleiro.coluna(casa) * lado, (7 - Tabuleiro.linha(casa)) * lado, lado, lado);
    }

    private void desenharCoordenadas(Graphics2D g) {
        int lado = lado();
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(10, lado / 6)));
        for (int i = 0; i < 8; i++) {
            // Letras (a-h) no rodapé, números (1-8) na lateral esquerda.
            // A cor é a da casa "oposta", para o texto aparecer.
            g.setColor(i % 2 == 0 ? CASA_CLARA : CASA_ESCURA);
            g.drawString(String.valueOf((char) ('a' + i)), i * lado + lado - lado / 5, 8 * lado - 4);
            g.setColor(i % 2 == 0 ? CASA_ESCURA : CASA_CLARA);
            g.drawString(String.valueOf(8 - i), 4, i * lado + lado / 5);
        }
    }

    private void desenharPecas(Graphics2D g) {
        int lado = lado();
        Font fonte = new Font(Font.SERIF, Font.PLAIN, (int) (lado * 0.8));

        for (int casa = 0; casa < 64; casa++) {
            Peca p = tabuleiro.get(casa);
            if (p == null) {
                continue;
            }
            int x = Tabuleiro.coluna(casa) * lado;
            int y = (7 - Tabuleiro.linha(casa)) * lado;

            // Transforma o símbolo da peça num "desenho" (forma geométrica) e centraliza na casa
            GlyphVector glifo = fonte.createGlyphVector(g.getFontRenderContext(), simbolo(p));
            var limites = glifo.getPixelBounds(null, 0, 0);
            float px = x + (lado - limites.width) / 2f - limites.x;
            float py = y + (lado - limites.height) / 2f - limites.y;
            Shape forma = glifo.getOutline(px, py);

            // Preenche com a cor da peça e contorna com a cor oposta
            boolean branca = p.cor() == Cor.BRANCO;
            g.setColor(branca ? Color.WHITE : new Color(30, 30, 30));
            g.fill(forma);
            g.setColor(branca ? Color.BLACK : new Color(140, 140, 140));
            g.setStroke(new BasicStroke(Math.max(1f, lado / 45f)));
            g.draw(forma);
        }
    }

    /** Símbolo Unicode de cada peça. Usamos sempre o "cheio"; a cor vem do preenchimento. */
    private static String simbolo(Peca p) {
        return switch (p.tipo()) {
            case REI -> "\u265A";      // ♚
            case DAMA -> "\u265B";     // ♛
            case TORRE -> "\u265C";    // ♜
            case BISPO -> "\u265D";    // ♝
            case CAVALO -> "\u265E";   // ♞
            case PEAO -> "\u265F";     // ♟
        };
    }
}