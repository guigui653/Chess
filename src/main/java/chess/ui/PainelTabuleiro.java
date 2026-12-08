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
import javax.swing.Timer;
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
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Área da janela que desenha o tabuleiro.
 * Dois modos: uma PARTIDA ao vivo (com cliques do humano) ou uma POSIÇÃO FIXA (ao navegar num PGN).
 * Os lances são animados e têm som, e uma seta pode mostrar a dica da IA.
 */
public class PainelTabuleiro extends JPanel {

    private static final Color CASA_CLARA = new Color(238, 238, 210);   // creme
    private static final Color CASA_ESCURA = new Color(118, 150, 86);    // verde-oliva
    private static final Color DESTAQUE_LANCE = new Color(205, 210, 106, 170);
    private static final Color DESTAQUE_XEQUE = new Color(230, 60, 60, 180);
    private static final Color DESTAQUE_SELECAO = new Color(100, 160, 230, 170);
    private static final Color BOLINHA = new Color(40, 40, 40, 90);
    private static final Color COR_DICA = new Color(255, 170, 0, 190);  // laranja semitransparente

    private static final int DURACAO_ANIMACAO_MS = 220;
    private static final int INTERVALO_QUADRO_MS = 15;   // ~60 quadros por segundo

    // Modo 1: partida ao vivo
    private Partida partida;
    private int selecionada = -1;      // casa da peça que o humano clicou; -1 = nenhuma

    // Modo 2: posição fixa (análise de PGN)
    private Tabuleiro posicaoFixa;
    private Lance lanceFixo;

    // Dica da IA (null = nenhuma)
    private Lance dica;

    // Animação
    private final Timer relogioAnimacao = new Timer(INTERVALO_QUADRO_MS, e -> proximoQuadro());
    private final List<int[]> animacoes = new ArrayList<>();   // cada item: {casaDeOrigem, casaDeDestino}
    private long inicioAnimacao;
    private Lance ultimoAnimado;                                // para não animar o mesmo lance duas vezes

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
        this.dica = null;
        this.ultimoAnimado = partida.getUltimoLance();   // a posição de partida já aparece pronta
        pararAnimacao();
        repaint();
    }

    /** Modo 2: mostra uma posição parada, destacando o lance que levou até ela (pode ser null). */
    public void mostrarPosicao(Tabuleiro posicao, Lance lanceQueLevouAqui) {
        Tabuleiro anterior = (partida == null) ? posicaoFixa : null;

        this.partida = null;
        this.posicaoFixa = posicao;
        this.lanceFixo = lanceQueLevouAqui;
        this.selecionada = -1;
        this.dica = null;

        // Só anima quando AVANÇAMOS um lance (voltar ou pular não anima)
        if (anterior != null && lanceQueLevouAqui != null && veioDe(anterior, lanceQueLevouAqui, posicao)) {
            animar(posicao, lanceQueLevouAqui);
        } else {
            pararAnimacao();
        }
        repaint();
    }

    /** Chamado a cada lance da partida ao vivo, para redesenhar. */
    public void atualizar() {
        if (partida != null) {
            Lance ultimo = partida.getUltimoLance();
            if (ultimo != null && ultimo != ultimoAnimado) {    // "!=": é um OBJETO lance novo?
                ultimoAnimado = ultimo;
                dica = null;                                    // a posição mudou: a dica não vale mais
                animar(partida.getTabuleiro(), ultimo);
            }
        }
        repaint();
    }

    /** Desenha uma seta com o lance sugerido pela IA. */
    public void mostrarDica(Lance lance) {
        this.dica = lance;
        repaint();
    }

    /** O tabuleiro que está aparecendo agora, seja qual for o modo. */
    public Tabuleiro getTabuleiroVisivel() {
        return (partida != null) ? partida.getTabuleiro() : posicaoFixa;
    }

    private Lance lanceDestacado() {
        return (partida != null) ? partida.getUltimoLance() : lanceFixo;
    }

    // ================= Animação e som =================

    /** "depois" é mesmo a posição "antes" com o lance aplicado? */
    private static boolean veioDe(Tabuleiro antes, Lance lance, Tabuleiro depois) {
        Peca p = antes.get(lance.de());
        if (p == null || p.cor() != antes.getVez()) {
            return false;
        }
        return antes.aplicar(lance).chavePosicao().equals(depois.chavePosicao());
    }

    /** Começa a animar o lance (e toca o som dele). "depois" é a posição já com o lance aplicado. */
    private void animar(Tabuleiro depois, Lance lance) {
        animacoes.clear();
        animacoes.add(new int[]{lance.de(), lance.para()});

        // Roque: a torre também desliza
        Peca p = depois.get(lance.para());
        int colunas = Math.abs(Tabuleiro.coluna(lance.de()) - Tabuleiro.coluna(lance.para()));
        boolean roque = p != null && p.tipo() == TipoPeca.REI && colunas == 2;
        if (roque) {
            boolean curto = Tabuleiro.coluna(lance.para()) == 6;
            int torreDe = curto ? lance.para() + 1 : lance.para() - 2;
            int torrePara = curto ? lance.para() - 1 : lance.para() + 1;
            animacoes.add(new int[]{torreDe, torrePara});
        }

        inicioAnimacao = System.currentTimeMillis();
        relogioAnimacao.restart();
        Sons.tocar(escolherSom(depois, lance, roque));
    }

    /** Do mais importante para o menos importante: fim > xeque > roque > captura > lance comum. */
    private static Sons.Som escolherSom(Tabuleiro depois, Lance lance, boolean roque) {
        if (GeradorLances.legais(depois).isEmpty()) {
            return Sons.Som.FIM;                    // xeque-mate ou afogamento
        }
        if (GeradorLances.emXeque(depois)) {
            return Sons.Som.XEQUE;
        }
        if (roque) {
            return Sons.Som.ROQUE;
        }
        return foiCaptura(depois, lance) ? Sons.Som.CAPTURAR : Sons.Som.MOVER;
    }

    /**
     * Descobre se houve captura olhando só a posição DEPOIS do lance (a peça capturada já sumiu!):
     * - peão (ou promoção): só captura andando na diagonal, ou seja, mudando de coluna;
     * - outras peças: o contador da regra dos 50 lances zera numa captura.
     */
    private static boolean foiCaptura(Tabuleiro depois, Lance lance) {
        Peca p = depois.get(lance.para());
        boolean mudouDeColuna = Tabuleiro.coluna(lance.de()) != Tabuleiro.coluna(lance.para());
        if (lance.promocao() != null || (p != null && p.tipo() == TipoPeca.PEAO)) {
            return mudouDeColuna;
        }
        return depois.getMeiosLancesSemProgresso() == 0;
    }

    private void proximoQuadro() {
        if (progresso() >= 1.0) {
            pararAnimacao();
        }
        repaint();
    }

    private void pararAnimacao() {
        relogioAnimacao.stop();
        animacoes.clear();
    }

    /** De 0.0 (começo) a 1.0 (fim), conforme o tempo que passou. */
    private double progresso() {
        double p = (System.currentTimeMillis() - inicioAnimacao) / (double) DURACAO_ANIMACAO_MS;
        return Math.min(1.0, p);
    }

    /** "Ease-out": começa rápido e freia no final, como um objeto de verdade. */
    private static double suavizar(double t) {
        return 1 - Math.pow(1 - t, 3);
    }

    /** Interpolação linear: o ponto entre "a" e "b", conforme o progresso "t". */
    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private boolean estaSendoAnimada(int casaDestino) {
        for (int[] a : animacoes) {
            if (a[1] == casaDestino) {
                return true;
            }
        }
        return false;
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
        Tabuleiro t = getTabuleiroVisivel();       // lê UMA vez: a partida pode mudar enquanto desenhamos
        if (t == null) {
            return;
        }
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        desenharCasas(g);
        desenharDestaques(g, t, lanceDestacado());
        desenharCoordenadas(g);
        desenharPecas(g, t);
        if (dica != null) {
            desenharSeta(g, dica);                 // por cima das peças, para aparecer bem
        }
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

    /** Seta do centro da casa de origem até o centro da casa de destino. */
    private void desenharSeta(Graphics2D g, Lance lance) {
        int lado = lado();
        double x1 = colunaNaTela(lance.de()) * lado + lado / 2.0;
        double y1 = linhaNaTela(lance.de()) * lado + lado / 2.0;
        double x2 = colunaNaTela(lance.para()) * lado + lado / 2.0;
        double y2 = linhaNaTela(lance.para()) * lado + lado / 2.0;

        double angulo = Math.atan2(y2 - y1, x2 - x1);   // para onde a seta aponta
        double comprimentoPonta = lado * 0.45;
        double meiaLarguraPonta = lado * 0.27;

        // Onde o corpo termina e a ponta começa (um pouco antes do destino)
        double xBase = x2 - Math.cos(angulo) * comprimentoPonta;
        double yBase = y2 - Math.sin(angulo) * comprimentoPonta;

        g.setColor(COR_DICA);

        // Corpo: uma linha grossa com a ponta arredondada
        g.setStroke(new BasicStroke((float) (lado * 0.16), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x1, y1, xBase, yBase));

        // Ponta: um triângulo. "angulo ± 90°" aponta para os dois lados da base
        double lateral = angulo + Math.PI / 2;
        Path2D ponta = new Path2D.Double();
        ponta.moveTo(x2, y2);
        ponta.lineTo(xBase + Math.cos(lateral) * meiaLarguraPonta, yBase + Math.sin(lateral) * meiaLarguraPonta);
        ponta.lineTo(xBase - Math.cos(lateral) * meiaLarguraPonta, yBase - Math.sin(lateral) * meiaLarguraPonta);
        ponta.closePath();
        g.fill(ponta);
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

        // 1) As peças paradas (as que estão se movendo são desenhadas depois)
        for (int casa = 0; casa < 64; casa++) {
            Peca p = t.get(casa);
            if (p == null || estaSendoAnimada(casa)) {
                continue;
            }
            desenharPeca(g, p, colunaNaTela(casa) * lado, linhaNaTela(casa) * lado, lado, fonte);
        }

        // 2) As peças em movimento, POR CIMA das outras
        double k = suavizar(progresso());
        for (int[] a : animacoes) {
            Peca p = t.get(a[1]);           // a peça já está no destino; só a DESENHAMOS no caminho
            if (p == null) {
                continue;
            }
            double x = lerp(colunaNaTela(a[0]) * lado, colunaNaTela(a[1]) * lado, k);
            double y = lerp(linhaNaTela(a[0]) * lado, linhaNaTela(a[1]) * lado, k);
            desenharPeca(g, p, x, y, lado, fonte);
        }
    }

    /** Desenha uma peça com o canto superior esquerdo em (x, y): pode ser entre duas casas. */
    private void desenharPeca(Graphics2D g, Peca p, double x, double y, int lado, Font fonte) {
        GlyphVector glifo = fonte.createGlyphVector(g.getFontRenderContext(), simbolo(p));
        var limites = glifo.getPixelBounds(null, 0, 0);
        float px = (float) (x + (lado - limites.width) / 2.0 - limites.x);
        float py = (float) (y + (lado - limites.height) / 2.0 - limites.y);
        Shape forma = glifo.getOutline(px, py);

        boolean branca = p.cor() == Cor.BRANCO;
        g.setColor(branca ? Color.WHITE : new Color(30, 30, 30));
        g.fill(forma);
        g.setColor(branca ? Color.BLACK : new Color(140, 140, 140));
        g.setStroke(new BasicStroke(Math.max(1f, lado / 45f)));
        g.draw(forma);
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