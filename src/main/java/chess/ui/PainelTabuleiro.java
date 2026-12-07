package chess.ui;

import chess.Partida;
import chess.jogadores.JogadorHumano;
import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Peca;
import chess.modelo.Tabuleiro;
import chess.modelo.TipoPeca;

import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.GlyphVector;
import java.util.List;

/**
 * Área da janela que desenha o tabuleiro.
 * Dois modos: uma PARTIDA ao vivo (com cliques do humano) ou uma POSIÇÃO FIXA (ao navegar num PGN).
 */
public class PainelTabuleiro extends JPanel {

    private static final Color CASA_CLARA = new Color(238, 238, 210);   // creme
    private static final Color CASA_ESCURA = new Color(118, 150, 86);    // verde-oliva
    private static final Color DESTAQUE_LANCE = new Color(205, 210, 106, 170);
    private static final Color DESTAQUE_XEQUE = new Color(230, 60, 60, 180);
    private static final Color DESTAQUE_SELECAO = new Color(100, 160, 230, 170);
    private static final Color BOLINHA = new Color(40, 40, 40, 90);

    // Modo 1: partida ao vivo
    private Partida partida;
    private int selecionada = -1;      // casa da peça que o humano clicou; -1 = nenhuma

    // Modo 2: posição fixa (análise de PGN)
    private Tabuleiro posicaoFixa;
    private Lance lanceFixo;

    public PainelTabuleiro() {
        setPreferredSize(new Dimension(560, 560));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                clique(e.getX(), e.getY());
            }
        });
    }

    /** Modo 1: mostra uma partida ao vivo. */
    public void setPartida(Partida partida) {
        this.partida = partida;
        this.posicaoFixa = null;
        this.lanceFixo = null;
        this.selecionada = -1;
        repaint();
    }

    /** Modo 2: mostra uma posição parada, destacando o lance que levou até ela (pode ser null). */
    public void mostrarPosicao(Tabuleiro posicao, Lance lanceQueLevouAqui) {
        this.partida = null;
        this.posicaoFixa = posicao;
        this.lanceFixo = lanceQueLevouAqui;
        this.selecionada = -1;
        repaint();
    }

    /** Chamado a cada lance, para redesenhar. */
    public void atualizar() {
        repaint();
    }

    /** O tabuleiro que deve aparecer agora, seja qual for o modo. */
    private Tabuleiro tabuleiroVisivel() {
        return (partida != null) ? partida.getTabuleiro() : posicaoFixa;
    }

    private Lance lanceDestacado() {
        return (partida != null) ? partida.getUltimoLance() : lanceFixo;
    }

    // ================= Coordenadas (com o tabuleiro possivelmente virado) =================

    private int lado() {
        return Math.min(getWidth(), getHeight()) / 8;
    }

    /** Vira o tabuleiro quando o humano joga só de pretas (para as peças dele ficarem embaixo). */
    private boolean invertido() {
        return partida != null
                && partida.getPretas() instanceof JogadorHumano
                && !(partida.getBrancas() instanceof JogadorHumano);
    }

    private int colunaNaTela(int casa) {
        return invertido() ? 7 - Tabuleiro.coluna(casa) : Tabuleiro.coluna(casa);
    }

    private int linhaNaTela(int casa) {
        return invertido() ? Tabuleiro.linha(casa) : 7 - Tabuleiro.linha(casa);
    }

    /** Ponto clicado na tela -> casa do tabuleiro (ou -1 se clicou fora). */
    private int casaEm(int x, int y) {
        int lado = lado();
        int colTela = x / lado;
        int linTela = y / lado;
        if (colTela < 0 || colTela > 7 || linTela < 0 || linTela > 7) {
            return -1;
        }
        int col = invertido() ? 7 - colTela : colTela;
        int lin = invertido() ? linTela : 7 - linTela;
        return Tabuleiro.casa(col, lin);
    }

    // ================= Mouse =================

    private void clique(int x, int y) {
        if (partida == null || partida.getMotivoDoFim() != null) {
            return;                                             // modo análise, ou partida encerrada
        }
        if (!(partida.getJogadorDaVez() instanceof JogadorHumano humano)) {
            return;                                             // não é a vez de um humano
        }
        int casa = casaEm(x, y);
        if (casa < 0) {
            return;
        }
        Tabuleiro t = partida.getTabuleiro();

        if (selecionada >= 0) {
            List<Lance> opcoes = GeradorLances.legais(t).stream()
                    .filter(l -> l.de() == selecionada && l.para() == casa)
                    .toList();
            if (!opcoes.isEmpty()) {
                Lance escolhido = (opcoes.size() == 1) ? opcoes.get(0) : perguntarPromocao(opcoes);
                selecionada = -1;
                if (escolhido != null) {
                    humano.entregar(escolhido);
                }
                repaint();
                return;
            }
        }

        Peca p = t.get(casa);
        selecionada = (p != null && p.cor() == t.getVez()) ? casa : -1;
        repaint();
    }

    private Lance perguntarPromocao(List<Lance> opcoes) {
        String[] nomes = {"Dama", "Torre", "Bispo", "Cavalo"};
        TipoPeca[] tipos = {TipoPeca.DAMA, TipoPeca.TORRE, TipoPeca.BISPO, TipoPeca.CAVALO};
        int escolha = JOptionPane.showOptionDialog(this, "Promover o peão para:", "Promoção",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, nomes, nomes[0]);
        if (escolha < 0) {
            return null;
        }
        for (Lance l : opcoes) {
            if (l.promocao() == tipos[escolha]) {
                return l;
            }
        }
        return null;
    }

    // ================= Desenho =================

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Tabuleiro t = tabuleiroVisivel();          // lê UMA vez: a partida pode mudar enquanto desenhamos
        if (t == null) {
            return;
        }
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        desenharCasas(g);
        desenharDestaques(g, t, lanceDestacado());
        desenharCoordenadas(g);
        desenharPecas(g, t);
        desenharBolinhas(g, t);
    }

    private void desenharCasas(Graphics2D g) {
        for (int casa = 0; casa < 64; casa++) {
            boolean clara = (Tabuleiro.coluna(casa) + Tabuleiro.linha(casa)) % 2 == 1;
            pintarCasa(g, casa, clara ? CASA_CLARA : CASA_ESCURA);
        }
    }

    private void desenharDestaques(Graphics2D g, Tabuleiro t, Lance ultimo) {
        if (ultimo != null) {
            pintarCasa(g, ultimo.de(), DESTAQUE_LANCE);
            pintarCasa(g, ultimo.para(), DESTAQUE_LANCE);
        }
        if (GeradorLances.emXeque(t)) {
            pintarCasa(g, t.casaDoRei(t.getVez()), DESTAQUE_XEQUE);
        }
        if (selecionada >= 0) {
            pintarCasa(g, selecionada, DESTAQUE_SELECAO);
        }
    }

    private void desenharBolinhas(Graphics2D g, Tabuleiro t) {
        if (selecionada < 0) {
            return;
        }
        int lado = lado();
        int diametro = lado / 3;
        g.setColor(BOLINHA);
        for (Lance l : GeradorLances.legais(t)) {
            if (l.de() == selecionada) {
                int x = colunaNaTela(l.para()) * lado + (lado - diametro) / 2;
                int y = linhaNaTela(l.para()) * lado + (lado - diametro) / 2;
                g.fillOval(x, y, diametro, diametro);
            }
        }
    }

    private void pintarCasa(Graphics2D g, int casa, Color cor) {
        int lado = lado();
        g.setColor(cor);
        g.fillRect(colunaNaTela(casa) * lado, linhaNaTela(casa) * lado, lado, lado);
    }

    private void desenharCoordenadas(Graphics2D g) {
        int lado = lado();
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(10, lado / 6)));
        for (int i = 0; i < 8; i++) {
            int col = invertido() ? 7 - i : i;
            int num = invertido() ? i + 1 : 8 - i;
            g.setColor(i % 2 == 0 ? CASA_CLARA : CASA_ESCURA);
            g.drawString(String.valueOf((char) ('a' + col)), i * lado + lado - lado / 5, 8 * lado - 4);
            g.setColor(i % 2 == 0 ? CASA_ESCURA : CASA_CLARA);
            g.drawString(String.valueOf(num), 4, i * lado + lado / 5);
        }
    }

    private void desenharPecas(Graphics2D g, Tabuleiro t) {
        int lado = lado();
        Font fonte = new Font(Font.SERIF, Font.PLAIN, (int) (lado * 0.8));

        for (int casa = 0; casa < 64; casa++) {
            Peca p = t.get(casa);
            if (p == null) {
                continue;
            }
            int x = colunaNaTela(casa) * lado;
            int y = linhaNaTela(casa) * lado;

            GlyphVector glifo = fonte.createGlyphVector(g.getFontRenderContext(), simbolo(p));
            var limites = glifo.getPixelBounds(null, 0, 0);
            float px = x + (lado - limites.width) / 2f - limites.x;
            float py = y + (lado - limites.height) / 2f - limites.y;
            Shape forma = glifo.getOutline(px, py);

            boolean branca = p.cor() == Cor.BRANCO;
            g.setColor(branca ? Color.WHITE : new Color(30, 30, 30));
            g.fill(forma);
            g.setColor(branca ? Color.BLACK : new Color(140, 140, 140));
            g.setStroke(new BasicStroke(Math.max(1f, lado / 45f)));
            g.draw(forma);
        }
    }

    private static String simbolo(Peca p) {
        return switch (p.tipo()) {
            case REI -> "\u265A";
            case DAMA -> "\u265B";
            case TORRE -> "\u265C";
            case BISPO -> "\u265D";
            case CAVALO -> "\u265E";
            case PEAO -> "\u265F";
        };
    }
}