package chess.ui;

import chess.Partida;
import chess.Pgn;
import chess.ia.AvaliadorAgressivo;
import chess.ia.AvaliadorDefensivo;
import chess.ia.AvaliadorEquilibrado;
import chess.ia.IAAleatoria;
import chess.ia.IAAlfaBeta;
import chess.jogadores.Jogador;
import chess.jogadores.JogadorHumano;
import chess.modelo.Cor;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A janela principal: menu de configuração, tabuleiro, lista de lances e placar. */
public class JanelaXadrez extends JFrame {

    private static final String[] TIPOS = {
            "Humano", "IA Equilibrada", "IA Agressiva", "IA Defensiva", "IA Aleatória"
    };
    private static final String[] NIVEIS = {
            "Fácil (2 lances)", "Médio (3 lances)", "Difícil (4 lances)"
    };

    // ===== Componentes =====
    private final JComboBox<String> comboBrancas = new JComboBox<>(TIPOS);
    private final JComboBox<String> comboPretas = new JComboBox<>(TIPOS);
    private final JComboBox<String> comboNivel = new JComboBox<>(NIVEIS);
    private final JSlider velocidade = new JSlider(0, 2000, 500);
    private final JCheckBox repetir = new JCheckBox("Repetir automaticamente (IA × IA)");
    private final PainelTabuleiro painel = new PainelTabuleiro();
    private final JTextArea textoLances = new JTextArea();
    private final JTextArea textoPlacar = new JTextArea();
    private final JLabel status = new JLabel(" ");

    // ===== Estado =====
    private Partida partidaAtual;
    private Thread threadAtual;
    private final Map<String, int[]> placar = new LinkedHashMap<>();   // nome -> {vitórias, empates, derrotas}

    public JanelaXadrez() {
        super("Xadrez — Humanos e IAs");
        montarTela();
        novaPartida();
    }

    // ================= Montagem da tela =================

    private void montarTela() {
        comboPretas.setSelectedItem("IA Equilibrada");
        comboNivel.setSelectedIndex(1);

        JButton botaoNova = new JButton("Nova partida");
        botaoNova.addActionListener(e -> novaPartida());   // EVENTO: clique no botão
        JButton botaoPgn = new JButton("Salvar PGN");
        botaoPgn.addActionListener(e -> salvarPgn());
        velocidade.addChangeListener(e -> {                 // EVENTO: mexeu na barra
            if (partidaAtual != null) {
                partidaAtual.setPausaEntreLancesMs(velocidade.getValue());
            }
        });

        // --- Topo: duas linhas de configurações ---
        JPanel linha1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        linha1.add(new JLabel("Brancas:"));
        linha1.add(comboBrancas);
        linha1.add(new JLabel("   Pretas:"));
        linha1.add(comboPretas);
        linha1.add(new JLabel("   Nível:"));
        linha1.add(comboNivel);
        linha1.add(botaoNova);
        linha1.add(botaoPgn);

        JPanel linha2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        linha2.add(new JLabel("Pausa entre lances (ms):"));
        velocidade.setMajorTickSpacing(500);
        velocidade.setPaintTicks(true);
        velocidade.setPaintLabels(true);
        linha2.add(velocidade);
        linha2.add(repetir);

        JPanel topo = new JPanel(new GridLayout(2, 1));
        topo.add(linha1);
        topo.add(linha2);

        // --- Lateral: lances + placar ---
        textoLances.setEditable(false);
        textoLances.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        textoPlacar.setEditable(false);
        textoPlacar.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JScrollPane rolagemLances = new JScrollPane(textoLances);
        rolagemLances.setBorder(BorderFactory.createTitledBorder("Lances"));
        JScrollPane rolagemPlacar = new JScrollPane(textoPlacar);
        rolagemPlacar.setBorder(BorderFactory.createTitledBorder("Placar (V / E / D)"));
        rolagemPlacar.setPreferredSize(new Dimension(300, 180));

        JPanel lateral = new JPanel(new BorderLayout(5, 5));
        lateral.add(rolagemLances, BorderLayout.CENTER);
        lateral.add(rolagemPlacar, BorderLayout.SOUTH);
        lateral.setPreferredSize(new Dimension(340, 560));

        // --- Rodapé: status ---
        status.setFont(status.getFont().deriveFont(Font.BOLD, 16f));
        status.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        // --- Junta tudo ---
        setLayout(new BorderLayout());
        add(topo, BorderLayout.NORTH);
        add(painel, BorderLayout.CENTER);
        add(lateral, BorderLayout.EAST);
        add(status, BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setLocationRelativeTo(null);
    }

    // ================= Partidas =================

    /** "Fábrica" de jogadores: transforma a opção escolhida na lista num objeto Jogador. */
    private Jogador criarJogador(String tipo) {
        int profundidade = comboNivel.getSelectedIndex() + 2;   // Fácil=2, Médio=3, Difícil=4
        return switch (tipo) {
            case "Humano" -> new JogadorHumano();
            case "IA Agressiva" -> new IAAlfaBeta(new AvaliadorAgressivo(), profundidade).silenciosa();
            case "IA Defensiva" -> new IAAlfaBeta(new AvaliadorDefensivo(), profundidade).silenciosa();
            case "IA Aleatória" -> new IAAleatoria();
            default -> new IAAlfaBeta(new AvaliadorEquilibrado(), profundidade).silenciosa();
        };
    }

    private void novaPartida() {
        // 1) Para a partida anterior, se houver
        if (partidaAtual != null) {
            partidaAtual.parar();
            threadAtual.interrupt();     // acorda quem estiver esperando (ex.: humano esperando clique)
        }

        // 2) Cria a nova
        Jogador brancas = criarJogador((String) comboBrancas.getSelectedItem());
        Jogador pretas = criarJogador((String) comboPretas.getSelectedItem());
        Partida partida = new Partida(brancas, pretas, false);
        partida.setPausaEntreLancesMs(velocidade.getValue());

        // 3) Ouvinte: copia a lista de lances AGORA (na thread da partida) e manda a tela atualizar depois
        partida.setOuvinte(p -> {
            List<String> lances = p.getLancesEmNotacao(true);
            SwingUtilities.invokeLater(() -> atualizarTela(p, lances));
        });

        partidaAtual = partida;
        textoLances.setText("");
        painel.setPartida(partida);

        // 4) Dispara a partida em segundo plano
        threadAtual = new Thread(partida::jogar);
        threadAtual.setDaemon(true);
        threadAtual.start();
    }

    // ================= Atualização da tela (sempre na EDT) =================

    private void atualizarTela(Partida p, List<String> lances) {
        if (p != partidaAtual) {
            return;     // aviso atrasado de uma partida antiga: ignora
        }
        painel.atualizar();
        mostrarLances(lances);

        // Status e fim de jogo
        String fim = p.getMotivoDoFim();
        if (fim != null) {
            status.setText(fim + "  (" + lances.size() + " lances)");
            registrarResultado(p);
            if (repetir.isSelected() && !temHumano(p)) {
                // Espera 2 segundos e começa outra (o Timer do Swing já roda na EDT)
                Timer espera = new Timer(2000, e -> {
                    if (partidaAtual == p) {
                        novaPartida();
                    }
                });
                espera.setRepeats(false);
                espera.start();
            }
        } else if (p.getJogadorDaVez() instanceof JogadorHumano) {
            boolean brancas = p.getTabuleiro().getVez() == Cor.BRANCO;
            status.setText("Sua vez! Clique numa peça " + (brancas ? "branca" : "preta"));
        } else {
            status.setText("Vez de: " + p.getJogadorDaVez().nome() + " — pensando...");
        }
    }

    /** Mostra os lances em pares: "1. e4       e5". */
    private void mostrarLances(List<String> lances) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lances.size(); i += 2) {
            String branco = lances.get(i);
            String preto = (i + 1 < lances.size()) ? lances.get(i + 1) : "";
            sb.append(String.format("%3d. %-9s %s%n", i / 2 + 1, branco, preto));
        }
        textoLances.setText(sb.toString());
        textoLances.setCaretPosition(textoLances.getDocument().getLength());   // rola até o fim
    }

    private boolean temHumano(Partida p) {
        return p.getBrancas() instanceof JogadorHumano || p.getPretas() instanceof JogadorHumano;
    }

    // ================= PGN =================

    /** Abre a janela "Salvar como..." e grava a partida atual num arquivo .pgn. */
    private void salvarPgn() {
        if (partidaAtual == null || partidaAtual.getNumeroDeLances() == 0) {
            JOptionPane.showMessageDialog(this, "Ainda não há lances para salvar.");
            return;
        }

        String sugestao = "partida_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")) + ".pgn";
        JFileChooser escolha = new JFileChooser();
        escolha.setDialogTitle("Salvar partida em PGN");
        escolha.setFileFilter(new FileNameExtensionFilter("Partidas de xadrez (*.pgn)", "pgn"));
        escolha.setSelectedFile(new File(sugestao));

        if (escolha.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;     // a pessoa clicou em Cancelar
        }

        File arquivo = escolha.getSelectedFile();
        if (!arquivo.getName().toLowerCase().endsWith(".pgn")) {
            arquivo = new File(arquivo.getParentFile(), arquivo.getName() + ".pgn");
        }

        try {
            Files.writeString(arquivo.toPath(), Pgn.gerar(partidaAtual), StandardCharsets.UTF_8);
            status.setText("Partida salva em " + arquivo.getName());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Não foi possível salvar:\n" + ex.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ================= Placar =================

    private void registrarResultado(Partida p) {
        Partida.Resultado r = p.getResultado();
        if (r == null) {
            return;     // partida interrompida não conta no placar
        }
        String nomeB = p.getBrancas().nome() + " [B]";
        String nomeP = p.getPretas().nome() + " [P]";
        int[] b = placar.computeIfAbsent(nomeB, k -> new int[3]);
        int[] pr = placar.computeIfAbsent(nomeP, k -> new int[3]);

        switch (r) {
            case VITORIA_BRANCAS -> { b[0]++; pr[2]++; }
            case VITORIA_PRETAS -> { pr[0]++; b[2]++; }
            case EMPATE -> { b[1]++; pr[1]++; }
        }

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, int[]> e : placar.entrySet()) {
            int[] v = e.getValue();
            sb.append(String.format("%-26s %2d/%2d/%2d%n", e.getKey(), v[0], v[1], v[2]));
        }
        textoPlacar.setText(sb.toString());
    }

    public static void main(String[] args) {
        // Tema escuro moderno + alguns ajustes finos de estilo
        com.formdev.flatlaf.FlatDarkLaf.setup();
        javax.swing.UIManager.put("Button.arc", 12);              // botões arredondados
        javax.swing.UIManager.put("Component.arc", 12);           // listas e campos arredondados
        javax.swing.UIManager.put("ScrollBar.thumbArc", 999);     // barra de rolagem em "pílula"
        javax.swing.UIManager.put("ScrollBar.width", 10);
        javax.swing.UIManager.put("TitlePane.unifiedBackground", true);
        javax.swing.UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 14));

        SwingUtilities.invokeLater(() -> new JanelaXadrez().setVisible(true));
    }
}