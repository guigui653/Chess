package chess.ui;

import chess.Partida;
import chess.Pgn;
import chess.Relogio;
import chess.ia.Analisador;
import chess.ia.Avaliador;
import chess.ia.AvaliadorAgressivo;
import chess.ia.AvaliadorDefensivo;
import chess.ia.AvaliadorEquilibrado;
import chess.ia.IAAleatoria;
import chess.ia.IAAlfaBeta;
import chess.jogadores.Jogador;
import chess.jogadores.JogadorHumano;
import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.NotacaoAlgebrica;
import chess.modelo.Tabuleiro;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.prefs.Preferences;

/** A janela principal: menu, tabuleiro, barra de avaliação, relógio, pausa, lances, placar e PGN. */
public class JanelaXadrez extends JFrame {

    private static final String[] TIPOS = {
            "Humano", "IA Equilibrada", "IA Agressiva", "IA Defensiva", "IA Aleatória"
    };
    private static final String[] NIVEIS = {
            "Fácil (2 lances)", "Médio (3 lances)", "Difícil (4 lances)", "Mestre (até 8, pelo tempo)"
    };
    private static final int[] PROFUNDIDADES = {2, 3, 4, 8};     // uma para cada nível acima
    private static final int NIVEL_MESTRE = 3;
    private static final long TEMPO_MESTRE_SEM_RELOGIO_MS = 5_000;

    /** Controles de tempo: o texto do menu e {tempo de cada lado, incremento} em milissegundos. */
    private static final String[] TEMPOS = {
            "Sem relógio", "1 min", "3 min + 2s", "5 min", "10 min", "15 min + 10s"
    };
    private static final long[][] TEMPOS_MS = {
            {0, 0}, {60_000, 0}, {180_000, 2_000}, {300_000, 0}, {600_000, 0}, {900_000, 10_000}
    };

    private static final int PROFUNDIDADE_DICA = 4;        // o "professor" pensa sempre no nível difícil
    private static final int PROFUNDIDADE_AVALIACAO = 2;   // a barra precisa ser rápida

    private static final Color RELOGIO_PARADO = new Color(55, 57, 62);
    private static final Color RELOGIO_ATIVO = new Color(60, 120, 70);
    private static final Color RELOGIO_URGENTE = new Color(170, 50, 50);

    /** Configurações que o programa lembra entre uma execução e outra. */
    private static final Preferences PREFERENCIAS = Preferences.userNodeForPackage(JanelaXadrez.class);

    /** Onde a partida em andamento é guardada ao fechar: C:\Users\<você>\.xadrez-java\partida-guardada.pgn */
    private static final Path ARQUIVO_GUARDADO =
            Path.of(System.getProperty("user.home"), ".xadrez-java", "partida-guardada.pgn");

    // ===== Componentes =====
    private final JComboBox<String> comboBrancas = new JComboBox<>(TIPOS);
    private final JComboBox<String> comboPretas = new JComboBox<>(TIPOS);
    private final JComboBox<String> comboNivel = new JComboBox<>(NIVEIS);
    private final JComboBox<String> comboTempo = new JComboBox<>(TEMPOS);
    private final JSlider velocidade = new JSlider(0, 2000, 500);
    private final JCheckBox repetir = new JCheckBox("Repetir (IA × IA)");
    private final JCheckBox som = new JCheckBox("Som");
    private final PainelTabuleiro painel = new PainelTabuleiro();
    private final BarraAvaliacao barra = new BarraAvaliacao();
    private final JLabel relogioBrancas = criarMostrador();
    private final JLabel relogioPretas = criarMostrador();
    private final JTextArea textoLances = new JTextArea();
    private final JTextArea textoPlacar = new JTextArea();
    private final JLabel status = new JLabel(" ");

    // ===== Estado: partida ao vivo =====
    private Partida partidaAtual;
    private Thread threadAtual;
    private final Map<String, int[]> placar = new LinkedHashMap<>();   // nome -> {vitórias, empates, derrotas}
    private boolean pensandoNaDica = false;

    // Com que configuração a partida atual COMEÇOU (os menus podem ter mudado depois)
    private String tipoBrancasAtual;
    private String tipoPretasAtual;
    private int nivelAtual;
    private int tempoAtual;

    // ===== Estado: barra de avaliação =====
    private final Analisador analisador = new Analisador(new AvaliadorEquilibrado(), PROFUNDIDADE_AVALIACAO);
    private Thread threadAvaliacao;
    private Tabuleiro posicaoAvaliada;          // a última posição mandada para análise

    // ===== Estado: análise de um PGN carregado =====
    private boolean modoAnalise = false;
    private final List<Tabuleiro> posicoesAnalise = new ArrayList<>();   // posição 0 = início
    private final List<Lance> lancesAnalise = new ArrayList<>();
    private final List<String> notacaoAnalise = new ArrayList<>();
    private int indiceAnalise = 0;                                       // quantos lances já foram jogados
    private String tituloAnalise = "";

    public JanelaXadrez() {
        super("Xadrez — Humanos e IAs");
        montarTela();
        configurarTeclado();
        setGlassPane(criarTelaDePausa());

        // Ao fechar a janela (no X), guarda a partida em andamento
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                guardarPartidaAoFechar();
            }
        });

        // Atualiza os mostradores do relógio 10 vezes por segundo
        new Timer(100, e -> atualizarRelogios()).start();

        // Só depois que a janela aparecer: oferece a partida guardada (ou começa uma nova)
        SwingUtilities.invokeLater(this::comecar);
    }

    // ================= Preferências =================

    /** Coloca nos componentes os valores da última vez (ou os padrões, na primeira vez). */
    private void carregarPreferencias() {
        comboBrancas.setSelectedItem(PREFERENCIAS.get("brancas", "Humano"));
        comboPretas.setSelectedItem(PREFERENCIAS.get("pretas", "IA Equilibrada"));

        int nivel = PREFERENCIAS.getInt("nivel", 1);
        comboNivel.setSelectedIndex(Math.max(0, Math.min(nivel, NIVEIS.length - 1)));   // protege de valores estranhos
        int tempo = PREFERENCIAS.getInt("tempo", 0);
        comboTempo.setSelectedIndex(Math.max(0, Math.min(tempo, TEMPOS.length - 1)));

        velocidade.setValue(PREFERENCIAS.getInt("velocidade", 500));
        repetir.setSelected(PREFERENCIAS.getBoolean("repetir", false));
        som.setSelected(PREFERENCIAS.getBoolean("som", true));
        Sons.setLigado(som.isSelected());
    }

    /** Grava o estado atual de todos os componentes. */
    private void salvarPreferencias() {
        PREFERENCIAS.put("brancas", (String) comboBrancas.getSelectedItem());
        PREFERENCIAS.put("pretas", (String) comboPretas.getSelectedItem());
        PREFERENCIAS.putInt("nivel", comboNivel.getSelectedIndex());
        PREFERENCIAS.putInt("tempo", comboTempo.getSelectedIndex());
        PREFERENCIAS.putInt("velocidade", velocidade.getValue());
        PREFERENCIAS.putBoolean("repetir", repetir.isSelected());
        PREFERENCIAS.putBoolean("som", som.isSelected());
    }

    // ================= Montagem da tela =================

    private void montarTela() {
        carregarPreferencias();     // ANTES dos "ouvintes", para não salvar no meio do carregamento

        JButton botaoNova = new JButton("Nova partida");
        botaoNova.addActionListener(e -> novaPartida());
        JButton botaoTrocar = new JButton("⇄");
        botaoTrocar.setToolTipText("Troca as cores: quem jogava de brancas passa a jogar de pretas");
        botaoTrocar.addActionListener(e -> trocarCores());
        JButton botaoDesfazer = new JButton("⟲ Desfazer");
        botaoDesfazer.setToolTipText("Volta até a sua última vez de jogar (Ctrl+Z)");
        botaoDesfazer.addActionListener(e -> desfazer());
        JButton botaoDica = new JButton("Dica");
        botaoDica.setToolTipText("A IA mostra com uma seta o melhor lance na posição da tela");
        botaoDica.addActionListener(e -> pedirDica());
        JButton botaoSalvar = new JButton("Salvar PGN");
        botaoSalvar.addActionListener(e -> salvarPgn());
        JButton botaoAbrir = new JButton("Abrir PGN");
        botaoAbrir.addActionListener(e -> abrirPgn());
        JButton botaoContinuar = new JButton("Continuar daqui");
        botaoContinuar.setToolTipText("Joga a partida carregada a partir do lance que está na tela");
        botaoContinuar.addActionListener(e -> continuarDaqui());
        JButton botaoPausar = new JButton("Pausar");
        botaoPausar.setToolTipText("Pausa a partida e o relógio (Ctrl+P)");
        botaoPausar.setFocusable(false);
        botaoPausar.addActionListener(e -> pausarPartida());

        // --- Qualquer mudança nas configurações é lembrada ---
        comboBrancas.addActionListener(e -> salvarPreferencias());
        comboPretas.addActionListener(e -> salvarPreferencias());
        comboNivel.addActionListener(e -> salvarPreferencias());
        comboTempo.setToolTipText("Vale a partir da próxima partida");
        comboTempo.addActionListener(e -> salvarPreferencias());
        repetir.addActionListener(e -> salvarPreferencias());
        som.setToolTipText("Liga ou desliga os efeitos sonoros");
        som.addActionListener(e -> {
            Sons.setLigado(som.isSelected());
            salvarPreferencias();
        });
        velocidade.addChangeListener(e -> {
            if (partidaAtual != null) {
                partidaAtual.setPausaEntreLancesMs(velocidade.getValue());
            }
            if (!velocidade.getValueIsAdjusting()) {    // só salva quando você SOLTA o slider
                salvarPreferencias();
            }
        });

        // --- Topo: duas linhas de configurações ---
        JPanel linha1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        linha1.add(new JLabel("Brancas:"));
        linha1.add(comboBrancas);
        linha1.add(botaoTrocar);
        linha1.add(new JLabel("Pretas:"));
        linha1.add(comboPretas);
        linha1.add(new JLabel("   Nível:"));
        linha1.add(comboNivel);
        linha1.add(botaoNova);
        linha1.add(botaoDesfazer);
        linha1.add(botaoDica);

        JPanel linha2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        linha2.add(new JLabel("Relógio:"));
        linha2.add(comboTempo);
        linha2.add(new JLabel("  Pausa (ms):"));
        velocidade.setMajorTickSpacing(500);
        velocidade.setPaintTicks(true);
        velocidade.setPaintLabels(true);
        linha2.add(velocidade);
        linha2.add(repetir);
        linha2.add(som);
        linha2.add(botaoSalvar);
        linha2.add(botaoAbrir);
        linha2.add(botaoContinuar);

        JPanel topo = new JPanel(new GridLayout(2, 1));
        topo.add(linha1);
        topo.add(linha2);

        // --- Centro: barra de avaliação + tabuleiro ---
        JPanel centro = new JPanel(new BorderLayout(4, 0));
        centro.add(barra, BorderLayout.WEST);
        centro.add(painel, BorderLayout.CENTER);

        // --- Lateral: relógios (+ pausar) + lances + navegação + placar ---
        JPanel mostradores = new JPanel(new GridLayout(1, 2, 6, 0));
        mostradores.add(relogioBrancas);
        mostradores.add(relogioPretas);
        JPanel relogios = new JPanel(new BorderLayout(6, 0));
        relogios.add(mostradores, BorderLayout.CENTER);
        relogios.add(botaoPausar, BorderLayout.EAST);

        textoLances.setEditable(false);
        textoLances.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        textoPlacar.setEditable(false);
        textoPlacar.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JScrollPane rolagemLances = new JScrollPane(textoLances);
        rolagemLances.setBorder(BorderFactory.createTitledBorder("Lances"));
        JScrollPane rolagemPlacar = new JScrollPane(textoPlacar);
        rolagemPlacar.setBorder(BorderFactory.createTitledBorder("Placar (V / E / D)"));
        rolagemPlacar.setPreferredSize(new Dimension(300, 140));

        JPanel navegacao = new JPanel(new GridLayout(1, 4, 4, 0));
        navegacao.add(botaoNavegacao("«", "Início", () -> irPara(0)));
        navegacao.add(botaoNavegacao("‹", "Lance anterior (seta ←)", () -> irPara(indiceAnalise - 1)));
        navegacao.add(botaoNavegacao("›", "Próximo lance (seta →)", () -> irPara(indiceAnalise + 1)));
        navegacao.add(botaoNavegacao("»", "Fim", () -> irPara(lancesAnalise.size())));

        JPanel parteDeBaixo = new JPanel(new BorderLayout(5, 5));
        parteDeBaixo.add(navegacao, BorderLayout.NORTH);
        parteDeBaixo.add(rolagemPlacar, BorderLayout.CENTER);

        JPanel lateral = new JPanel(new BorderLayout(5, 5));
        lateral.add(relogios, BorderLayout.NORTH);
        lateral.add(rolagemLances, BorderLayout.CENTER);
        lateral.add(parteDeBaixo, BorderLayout.SOUTH);
        lateral.setPreferredSize(new Dimension(340, 560));

        // --- Rodapé: status ---
        status.setFont(status.getFont().deriveFont(Font.BOLD, 16f));
        status.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        // --- Junta tudo ---
        setLayout(new BorderLayout());
        add(topo, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
        add(lateral, BorderLayout.EAST);
        add(status, BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setLocationRelativeTo(null);
    }

    private JButton botaoNavegacao(String texto, String dica, Runnable acao) {
        JButton botao = new JButton(texto);
        botao.setFont(botao.getFont().deriveFont(Font.BOLD, 18f));
        botao.setToolTipText(dica);                 // texto que aparece ao parar o mouse em cima
        botao.setFocusable(false);                  // assim as setas do teclado continuam funcionando
        botao.addActionListener(e -> acao.run());
        return botao;
    }

    /** Um mostrador de relógio: texto grande, centralizado, com fundo colorido. */
    private static JLabel criarMostrador() {
        JLabel mostrador = new JLabel("—", SwingConstants.CENTER);
        mostrador.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        mostrador.setOpaque(true);                  // sem isso, o fundo colorido não aparece
        mostrador.setBackground(RELOGIO_PARADO);
        mostrador.setForeground(Color.WHITE);
        mostrador.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 6));
        return mostrador;
    }

    /** A "cortina" da pausa: escurece a janela inteira, esconde o tabuleiro e bloqueia os cliques. */
    private JPanel criarTelaDePausa() {
        JPanel tela = new JPanel(new GridBagLayout()) {     // GridBagLayout sozinho centraliza o conteúdo
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(15, 15, 18, 235));     // quase opaco: não dá para estudar a posição 😉
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        tela.setOpaque(false);
        tela.addMouseListener(new MouseAdapter() {
            // vazio de propósito: "engole" os cliques para não chegarem ao tabuleiro
        });

        JLabel titulo = new JLabel("Partida pausada", SwingConstants.CENTER);
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 34));
        titulo.setForeground(Color.WHITE);

        JLabel subtitulo = new JLabel("O relógio está parado. Pode ir tomar seu café!", SwingConstants.CENTER);
        subtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        subtitulo.setForeground(new Color(200, 200, 200));

        JButton continuar = new JButton("▶  Continuar");
        continuar.setFont(new Font("Segoe UI", Font.BOLD, 18));
        continuar.addActionListener(e -> continuarPartida());

        JPanel caixa = new JPanel(new GridLayout(3, 1, 0, 14));
        caixa.setOpaque(false);
        caixa.add(titulo);
        caixa.add(subtitulo);
        caixa.add(continuar);
        tela.add(caixa);
        return tela;
    }

    /** Atalhos: ← e → navegam; Ctrl+Z desfaz; Ctrl+P pausa/continua. Funcionam na janela inteira. */
    private void configurarTeclado() {
        JComponent raiz = getRootPane();
        raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("LEFT"), "anterior");
        raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("RIGHT"), "proximo");
        raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("control Z"), "desfazer");
        raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("control P"), "pausar");
        raiz.getActionMap().put("anterior", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                irPara(indiceAnalise - 1);
            }
        });
        raiz.getActionMap().put("proximo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                irPara(indiceAnalise + 1);
            }
        });
        raiz.getActionMap().put("desfazer", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                desfazer();
            }
        });
        raiz.getActionMap().put("pausar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (estaPausado()) {
                    continuarPartida();
                } else {
                    pausarPartida();
                }
            }
        });
    }

    // ================= Começo: partida guardada ou nova =================

    /** Roda logo depois que a janela aparece. */
    private void comecar() {
        if (Files.exists(ARQUIVO_GUARDADO)) {
            int resposta = JOptionPane.showConfirmDialog(this,
                    "Você tem uma partida guardada.\nQuer continuar de onde parou?",
                    "Partida guardada", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (resposta == JOptionPane.YES_OPTION && retomarPartidaGuardada()) {
                return;
            }
        }
        novaPartida();
    }

    /** Guarda a partida em andamento (ou apaga a guardada, se não houver nada para guardar). */
    private void guardarPartidaAoFechar() {
        Partida p = partidaAtual;
        try {
            boolean temOQueGuardar = p != null && !modoAnalise
                    && p.getMotivoDoFim() == null && p.getNumeroDeLances() > 0;
            if (!temOQueGuardar) {
                Files.deleteIfExists(ARQUIVO_GUARDADO);
                return;
            }

            // Tags extras: tudo o que o PGN normal não guarda, mas é preciso para retomar
            Map<String, String> extras = new LinkedHashMap<>();
            extras.put("XBrancas", tipoBrancasAtual);
            extras.put("XPretas", tipoPretasAtual);
            extras.put("XNivel", String.valueOf(nivelAtual));
            extras.put("XTempo", String.valueOf(tempoAtual));
            Relogio r = p.getRelogio();
            if (r != null) {
                extras.put("XRelogioBrancas", String.valueOf(r.restante(Cor.BRANCO)));
                extras.put("XRelogioPretas", String.valueOf(r.restante(Cor.PRETO)));
            }

            Files.createDirectories(ARQUIVO_GUARDADO.getParent());      // cria a pasta, se não existir
            Files.writeString(ARQUIVO_GUARDADO, Pgn.gerar(p, extras), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            System.err.println("Não foi possível guardar a partida: " + ex.getMessage());
        }
    }

    /** Lê a partida guardada e continua exatamente de onde parou (já pausada). */
    private boolean retomarPartidaGuardada() {
        try {
            String texto = Files.readString(ARQUIVO_GUARDADO, StandardCharsets.UTF_8);
            Pgn.PartidaCarregada guardada = Pgn.ler(texto);
            Map<String, String> tags = guardada.tags();

            // Volta os menus para como estavam naquela partida
            comboBrancas.setSelectedItem(tags.getOrDefault("XBrancas", "Humano"));
            comboPretas.setSelectedItem(tags.getOrDefault("XPretas", "IA Equilibrada"));
            comboNivel.setSelectedIndex(Integer.parseInt(tags.getOrDefault("XNivel", "1")));
            comboTempo.setSelectedIndex(Integer.parseInt(tags.getOrDefault("XTempo", "0")));
            lembrarConfiguracaoDaPartida();

            // O relógio volta com o tempo que cada um tinha
            Relogio relogio = null;
            if (tags.containsKey("XRelogioBrancas") && tags.containsKey("XRelogioPretas")) {
                relogio = new Relogio(
                        Long.parseLong(tags.get("XRelogioBrancas")),
                        Long.parseLong(tags.get("XRelogioPretas")),
                        TEMPOS_MS[tempoAtual][1]);
            }

            Jogador brancas = criarJogador(tipoBrancasAtual);
            Jogador pretas = criarJogador(tipoPretasAtual);
            iniciarPartida(brancas, pretas, guardada.posicaoInicial(), guardada.lances(), relogio);

            Files.deleteIfExists(ARQUIVO_GUARDADO);     // já foi retomada (será guardada de novo ao fechar)
            pausarPartida();                            // volta pausada: você decide quando o relógio anda
            return true;
        } catch (IOException | RuntimeException ex) {
            mostrarErro("Não foi possível retomar a partida guardada:\n" + ex.getMessage());
            return false;
        }
    }

    // ================= Pausa =================

    private boolean estaPausado() {
        return getGlassPane().isVisible();
    }

    private void pausarPartida() {
        if (partidaAtual == null || modoAnalise) {
            status.setText("Não há partida em andamento para pausar");
            return;
        }
        if (partidaAtual.pausar()) {
            getGlassPane().setVisible(true);        // a "cortina" desce
        }
    }

    private void continuarPartida() {
        getGlassPane().setVisible(false);           // a "cortina" sobe
        if (partidaAtual != null) {
            partidaAtual.retomar();
        }
    }

    // ================= Partidas ao vivo =================

    /** "Fábrica" de jogadores: transforma a opção escolhida na lista num objeto Jogador. */
    private Jogador criarJogador(String tipo) {
        return switch (tipo) {
            case "Humano" -> new JogadorHumano();
            case "IA Agressiva" -> criarIA(new AvaliadorAgressivo());
            case "IA Defensiva" -> criarIA(new AvaliadorDefensivo());
            case "IA Aleatória" -> new IAAleatoria();
            default -> criarIA(new AvaliadorEquilibrado());
        };
    }

    /** Uma IA alfa-beta no nível escolhido no menu. */
    private IAAlfaBeta criarIA(Avaliador avaliador) {
        int nivel = comboNivel.getSelectedIndex();
        IAAlfaBeta ia = new IAAlfaBeta(avaliador, PROFUNDIDADES[nivel]).silenciosa();
        if (nivel == NIVEL_MESTRE) {
            ia.comTempoPorLance(TEMPO_MESTRE_SEM_RELOGIO_MS);    // sem relógio, não pensa para sempre
        }
        return ia;
    }

    /** Cria o relógio escolhido no menu (ou null, para "Sem relógio"). */
    private Relogio criarRelogio() {
        int i = comboTempo.getSelectedIndex();
        if (i <= 0) {
            return null;
        }
        return new Relogio(TEMPOS_MS[i][0], TEMPOS_MS[i][1]);
    }

    /** Anota com que configuração a partida está começando (para poder guardá-la depois). */
    private void lembrarConfiguracaoDaPartida() {
        tipoBrancasAtual = (String) comboBrancas.getSelectedItem();
        tipoPretasAtual = (String) comboPretas.getSelectedItem();
        nivelAtual = comboNivel.getSelectedIndex();
        tempoAtual = comboTempo.getSelectedIndex();
    }

    /** Para a partida ao vivo, se houver uma rodando. */
    private void pararPartidaAtual() {
        if (partidaAtual != null) {
            partidaAtual.parar();
            threadAtual.interrupt();
            partidaAtual = null;
        }
    }

    /** Partida nova, da posição inicial. */
    private void novaPartida() {
        iniciarPartida(Tabuleiro.posicaoInicial(), List.of());
    }

    /** Troca o que está escolhido para as brancas e para as pretas, e começa de novo. */
    private void trocarCores() {
        Object brancas = comboBrancas.getSelectedItem();
        comboBrancas.setSelectedItem(comboPretas.getSelectedItem());
        comboPretas.setSelectedItem(brancas);
        novaPartida();
    }

    /** Continua a partida carregada a partir do lance que está na tela. */
    private void continuarDaqui() {
        if (!modoAnalise) {
            JOptionPane.showMessageDialog(this,
                    "Primeiro abra um PGN e navegue até o lance de onde quer continuar.");
            return;
        }
        // subList(0, n) = os n primeiros lances; List.copyOf garante uma cópia independente
        List<Lance> jaJogados = List.copyOf(lancesAnalise.subList(0, indiceAnalise));
        iniciarPartida(posicoesAnalise.get(0), jaJogados);
    }

    /** Volta no tempo até a última vez em que um humano ia jogar. */
    private void desfazer() {
        if (estaPausado()) {
            return;
        }
        if (modoAnalise) {
            irPara(indiceAnalise - 1);      // analisando um PGN: desfazer = voltar um lance
            return;
        }
        Partida p = partidaAtual;
        if (p == null || !temHumano(p)) {
            status.setText("Desfazer só funciona quando há um humano jogando");
            return;
        }

        List<Lance> lances = p.getHistorico();
        Tabuleiro inicio = p.getPosicaoInicial();

        // Tira lances do fim até cair na vez de um humano
        int manter = lances.size() - 1;
        while (manter >= 0 && !(jogadorDepoisDe(p, inicio, manter) instanceof JogadorHumano)) {
            manter--;
        }
        if (manter < 0) {
            status.setText("Não há lances para desfazer");
            return;
        }

        // Mesmos jogadores e o MESMO tempo que cada um tinha (desfazer não devolve tempo!)
        Relogio relogio = (p.getRelogio() == null) ? null : p.getRelogio().copia();
        iniciarPartida(p.getBrancas(), p.getPretas(), inicio, lances.subList(0, manter), relogio);
    }

    /** Quem estaria na vez depois de "quantosLances" lances jogados a partir de "inicio". */
    private static Jogador jogadorDepoisDe(Partida p, Tabuleiro inicio, int quantosLances) {
        Cor vez = (quantosLances % 2 == 0) ? inicio.getVez() : inicio.getVez().oposta();
        return (vez == Cor.BRANCO) ? p.getBrancas() : p.getPretas();
    }

    /** Começa uma partida com os jogadores e o relógio escolhidos nos menus. */
    private void iniciarPartida(Tabuleiro inicio, List<Lance> lancesAnteriores) {
        lembrarConfiguracaoDaPartida();
        Jogador brancas = criarJogador(tipoBrancasAtual);
        Jogador pretas = criarJogador(tipoPretasAtual);
        iniciarPartida(brancas, pretas, inicio, lancesAnteriores, criarRelogio());
    }

    /** Começa uma partida ao vivo a partir de "inicio", já com os lances anteriores aplicados. */
    private void iniciarPartida(Jogador brancas, Jogador pretas, Tabuleiro inicio,
                                List<Lance> lancesAnteriores, Relogio relogio) {
        pararPartidaAtual();
        modoAnalise = false;
        getGlassPane().setVisible(false);           // uma partida nova nunca começa pausada

        Partida partida = new Partida(brancas, pretas, false, inicio, lancesAnteriores);
        partida.setPausaEntreLancesMs(velocidade.getValue());
        partida.setRelogio(relogio);

        partida.setOuvinte(p -> {
            List<String> lances = p.getLancesEmNotacao(true);
            SwingUtilities.invokeLater(() -> atualizarTela(p, lances));
        });

        partidaAtual = partida;
        textoLances.setText("");
        painel.setPartida(partida);

        threadAtual = new Thread(partida::jogar);
        threadAtual.setDaemon(true);
        threadAtual.start();
    }

    // ================= Relógio na tela =================

    /** Chamado 10 vezes por segundo pelo Timer: só LÊ o relógio e mostra. */
    private void atualizarRelogios() {
        Relogio r = (partidaAtual == null || modoAnalise) ? null : partidaAtual.getRelogio();
        if (r == null) {
            mostrar(relogioBrancas, "Brancas  —", RELOGIO_PARADO);
            mostrar(relogioPretas, "Pretas  —", RELOGIO_PARADO);
            return;
        }
        Cor correndo = r.getCorrendo();
        mostrarTempo(relogioBrancas, "♔ ", r.restante(Cor.BRANCO), correndo == Cor.BRANCO);
        mostrarTempo(relogioPretas, "♚ ", r.restante(Cor.PRETO), correndo == Cor.PRETO);
    }

    private void mostrarTempo(JLabel mostrador, String icone, long restanteMs, boolean ativo) {
        Color fundo = RELOGIO_PARADO;
        if (ativo) {
            fundo = (restanteMs < 10_000) ? RELOGIO_URGENTE : RELOGIO_ATIVO;
        }
        mostrar(mostrador, icone + Relogio.formatar(restanteMs), fundo);
    }

    private static void mostrar(JLabel mostrador, String texto, Color fundo) {
        if (!texto.equals(mostrador.getText())) {
            mostrador.setText(texto);               // só mexe se mudou: evita redesenhar à toa
        }
        mostrador.setBackground(fundo);
    }

    // ================= Barra de avaliação =================

    /** Manda analisar a posição da tela (numa thread separada) e atualiza a barra quando terminar. */
    private void atualizarAvaliacao() {
        barra.setInvertida(tabuleiroVirado());

        Tabuleiro posicao = painel.getTabuleiroVisivel();
        if (posicao == null || posicao == posicaoAvaliada) {
            return;                                 // nada novo para analisar
        }
        posicaoAvaliada = posicao;

        if (threadAvaliacao != null) {
            threadAvaliacao.interrupt();            // a análise anterior ficou velha: cancela
        }
        threadAvaliacao = new Thread(() -> {
            int nota = analisador.avaliar(posicao);
            if (Thread.currentThread().isInterrupted()) {
                return;                             // foi cancelada: a nota não vale
            }
            SwingUtilities.invokeLater(() -> {
                if (painel.getTabuleiroVisivel() == posicao) {
                    barra.setAvaliacao(nota);
                }
            });
        });
        threadAvaliacao.setDaemon(true);
        threadAvaliacao.start();
    }

    /** Mesma regra do PainelTabuleiro: vira quando o humano joga só de pretas. */
    private boolean tabuleiroVirado() {
        return !modoAnalise
                && partidaAtual != null
                && partidaAtual.getPretas() instanceof JogadorHumano
                && !(partidaAtual.getBrancas() instanceof JogadorHumano);
    }

    // ================= Dica da IA =================

    /** Pede para uma IA forte analisar a posição da tela (numa thread separada). */
    private void pedirDica() {
        if (pensandoNaDica || estaPausado()) {
            return;                                 // já tem uma dica sendo calculada, ou está pausado
        }
        boolean vezDeHumano = partidaAtual != null && partidaAtual.getJogadorDaVez() instanceof JogadorHumano;
        if (!modoAnalise && !vezDeHumano) {
            status.setText("A dica é para quando for a sua vez (ou ao analisar um PGN)");
            return;
        }
        Tabuleiro posicao = painel.getTabuleiroVisivel();
        if (posicao == null || GeradorLances.legais(posicao).isEmpty()) {
            status.setText("Não há lances possíveis nesta posição");
            return;
        }

        pensandoNaDica = true;
        status.setText("A IA está procurando o melhor lance...");
        Jogador professor = new IAAlfaBeta(new AvaliadorEquilibrado(), PROFUNDIDADE_DICA).silenciosa();

        Thread pensador = new Thread(() -> {
            Lance sugestao = null;
            try {
                sugestao = professor.escolherLance(posicao);
            } finally {
                Lance resposta = sugestao;          // lambdas só aceitam variáveis "efetivamente finais"
                SwingUtilities.invokeLater(() -> receberDica(posicao, resposta));
            }
        });
        pensador.setDaemon(true);
        pensador.start();
    }

    /** Chega na EDT quando a IA termina de pensar. */
    private void receberDica(Tabuleiro posicaoAnalisada, Lance sugestao) {
        pensandoNaDica = false;
        if (sugestao == null || painel.getTabuleiroVisivel() != posicaoAnalisada) {
            return;                                 // a posição mudou enquanto a IA pensava: dica velha
        }
        painel.mostrarDica(sugestao);
        status.setText("Dica: " + NotacaoAlgebrica.san(posicaoAnalisada, sugestao, true));
    }

    // ================= Atualização da tela (sempre na EDT) =================

    private void atualizarTela(Partida p, List<String> lances) {
        if (p != partidaAtual) {
            return;     // aviso atrasado de uma partida antiga: ignora
        }
        painel.atualizar();
        atualizarAvaliacao();
        mostrarLances(lances, -1);

        String fim = p.getMotivoDoFim();
        if (fim != null) {
            status.setText(fim + "  (" + lances.size() + " lances)");
            registrarResultado(p);
            if (repetir.isSelected() && !temHumano(p)) {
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

    /**
     * Mostra os lances em pares: "1. e4       e5".
     * @param destaque índice do lance a marcar com [colchetes], ou -1 para nenhum
     */
    private void mostrarLances(List<String> lances, int destaque) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lances.size(); i += 2) {
            String branco = marcar(lances.get(i), i == destaque);
            String preto = (i + 1 < lances.size()) ? marcar(lances.get(i + 1), i + 1 == destaque) : "";
            sb.append(String.format("%3d. %-10s %s%n", i / 2 + 1, branco, preto));
        }
        textoLances.setText(sb.toString());
        if (destaque < 0) {
            textoLances.setCaretPosition(textoLances.getDocument().getLength());   // rola até o fim
        }
    }

    private static String marcar(String lance, boolean destacar) {
        return destacar ? "[" + lance + "]" : " " + lance;
    }

    private boolean temHumano(Partida p) {
        return p.getBrancas() instanceof JogadorHumano || p.getPretas() instanceof JogadorHumano;
    }

    // ================= Salvar PGN =================

    private void salvarPgn() {
        if (partidaAtual == null || partidaAtual.getNumeroDeLances() == 0) {
            JOptionPane.showMessageDialog(this, "Não há uma partida em andamento para salvar.");
            return;
        }

        String sugestao = "partida_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")) + ".pgn";
        JFileChooser escolha = criarEscolhaDeArquivo("Salvar partida em PGN");
        escolha.setSelectedFile(new File(sugestao));

        if (escolha.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File arquivo = escolha.getSelectedFile();
        if (!arquivo.getName().toLowerCase().endsWith(".pgn")) {
            arquivo = new File(arquivo.getParentFile(), arquivo.getName() + ".pgn");
        }

        try {
            Files.writeString(arquivo.toPath(), Pgn.gerar(partidaAtual), StandardCharsets.UTF_8);
            status.setText("Partida salva em " + arquivo.getName());
        } catch (IOException ex) {
            mostrarErro("Não foi possível salvar:\n" + ex.getMessage());
        }
    }

    // ================= Abrir PGN (modo análise) =================

    private void abrirPgn() {
        JFileChooser escolha = criarEscolhaDeArquivo("Abrir partida PGN");
        if (escolha.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Pgn.PartidaCarregada carregada;
        try {
            String texto = Files.readString(escolha.getSelectedFile().toPath(), StandardCharsets.UTF_8);
            carregada = Pgn.ler(texto);
        } catch (IOException ex) {
            mostrarErro("Não foi possível ler o arquivo:\n" + ex.getMessage());
            return;
        } catch (IllegalArgumentException ex) {
            mostrarErro("O arquivo tem um problema:\n" + ex.getMessage());
            return;
        }

        // Pré-calcula TODAS as posições: navegar fica instantâneo
        pararPartidaAtual();
        modoAnalise = true;
        posicoesAnalise.clear();
        lancesAnalise.clear();
        notacaoAnalise.clear();

        Tabuleiro t = carregada.posicaoInicial();
        posicoesAnalise.add(t);
        for (Lance l : carregada.lances()) {
            notacaoAnalise.add(NotacaoAlgebrica.san(t, l, true));   // em português, para a tela
            t = t.aplicar(l);
            lancesAnalise.add(l);
            posicoesAnalise.add(t);
        }

        String brancas = carregada.tags().getOrDefault("White", "?");
        String pretas = carregada.tags().getOrDefault("Black", "?");
        tituloAnalise = brancas + " × " + pretas + "  (" + carregada.resultado() + ")";
        irPara(0);
    }

    /** Vai para a posição depois de "indice" lances (0 = posição inicial). */
    private void irPara(int indice) {
        if (!modoAnalise) {
            return;
        }
        indiceAnalise = Math.max(0, Math.min(indice, lancesAnalise.size()));   // não deixa sair dos limites

        Lance ultimo = (indiceAnalise > 0) ? lancesAnalise.get(indiceAnalise - 1) : null;
        painel.mostrarPosicao(posicoesAnalise.get(indiceAnalise), ultimo);
        atualizarAvaliacao();
        mostrarLances(notacaoAnalise, indiceAnalise - 1);
        status.setText(tituloAnalise + "   —   lance " + indiceAnalise + " de " + lancesAnalise.size()
                + "   (use ← →)");
    }

    // ================= Utilitários =================

    private JFileChooser criarEscolhaDeArquivo(String titulo) {
        JFileChooser escolha = new JFileChooser();
        escolha.setDialogTitle(titulo);
        escolha.setFileFilter(new FileNameExtensionFilter("Partidas de xadrez (*.pgn)", "pgn"));
        return escolha;
    }

    private void mostrarErro(String mensagem) {
        JOptionPane.showMessageDialog(this, mensagem, "Erro", JOptionPane.ERROR_MESSAGE);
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
        javax.swing.UIManager.put("Button.arc", 12);
        javax.swing.UIManager.put("Component.arc", 12);
        javax.swing.UIManager.put("ScrollBar.thumbArc", 999);
        javax.swing.UIManager.put("ScrollBar.width", 10);
        javax.swing.UIManager.put("TitlePane.unifiedBackground", true);
        javax.swing.UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 14));

        SwingUtilities.invokeLater(() -> new JanelaXadrez().setVisible(true));
    }
}