package chess;

import chess.jogadores.Jogador;
import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.NotacaoAlgebrica;
import chess.modelo.Peca;
import chess.modelo.Tabuleiro;
import chess.modelo.TipoPeca;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/** Controla uma partida do início ao fim: turnos, relógio, pausa, regras de término e histórico. */
public class Partida {

    /** Os três resultados possíveis de uma partida de xadrez. */
    public enum Resultado { VITORIA_BRANCAS, VITORIA_PRETAS, EMPATE }

    /** Quem quiser ser avisado a cada mudança (ex.: a janela) implementa esta interface. */
    public interface Ouvinte {
        void aoAtualizar(Partida partida);
    }

    private final Jogador brancas;
    private final Jogador pretas;
    private final boolean mostrar;
    private final Tabuleiro posicaoInicial;         // de onde a partida começou (para rejogar / desfazer)

    // "volatile": estes campos são lidos por OUTRA thread (a da tela)
    private volatile Tabuleiro tabuleiro;
    private volatile Lance ultimoLance;
    private volatile String motivoDoFim;
    private volatile Resultado resultado;           // null enquanto não terminou
    private volatile boolean interrompida = false;
    private volatile int pausaEntreLancesMs = 0;
    private volatile Relogio relogio;               // null = partida sem relógio

    // Pausa: tudo o que mexe nestes campos acontece "dentro" da travaPausa
    private final Object travaPausa = new Object();
    private volatile boolean pausada = false;
    private boolean pensando = false;               // alguém está escolhendo um lance agora?
    private Cor corPausada;                         // de quem era o relógio que a pausa parou

    // Listas seguras para serem lidas pela tela enquanto a partida escreve nelas
    private final List<Lance> historico = new CopyOnWriteArrayList<>();
    private final List<String> lancesIngles = new CopyOnWriteArrayList<>();      // "Nf3" (para o PGN)
    private final List<String> lancesPortugues = new CopyOnWriteArrayList<>();   // "Cf3" (para a tela)

    private final Map<String, Integer> repeticoes = new HashMap<>();
    private Ouvinte ouvinte;

    /** Partida nova, da posição inicial. */
    public Partida(Jogador brancas, Jogador pretas, boolean mostrar) {
        this(brancas, pretas, mostrar, Tabuleiro.posicaoInicial(), List.of());
    }

    /**
     * Partida que continua de onde outra parou.
     * @param inicio            posição de onde a partida começou
     * @param lancesAnteriores  lances já jogados a partir de "inicio" (são "rejogados" aqui)
     */
    public Partida(Jogador brancas, Jogador pretas, boolean mostrar,
                   Tabuleiro inicio, List<Lance> lancesAnteriores) {
        this.brancas = brancas;
        this.pretas = pretas;
        this.mostrar = mostrar;
        this.posicaoInicial = inicio;
        this.tabuleiro = inicio;
        registrarPosicao();

        // Rejoga o passado: assim o histórico, a notação e as repetições ficam completos
        for (Lance lance : lancesAnteriores) {
            registrarLance(lance);
        }
    }

    public void setOuvinte(Ouvinte ouvinte) {
        this.ouvinte = ouvinte;
    }

    /** Tempo mínimo entre um lance e outro, para dar tempo de assistir. */
    public void setPausaEntreLancesMs(int ms) {
        this.pausaEntreLancesMs = ms;
    }

    /** Liga o relógio de xadrez nesta partida (chame ANTES de jogar). null = sem relógio. */
    public void setRelogio(Relogio relogio) {
        this.relogio = relogio;
    }

    public Relogio getRelogio() {
        return relogio;
    }

    /** Pede para a partida parar no próximo lance (e acorda ela, se estiver pausada). */
    public void parar() {
        interrompida = true;
        synchronized (travaPausa) {
            travaPausa.notifyAll();
        }
    }

    // ================= Pausa =================

    /** Pausa a partida: o relógio para e nenhum lance entra até retomar. Devolve false se não deu. */
    public boolean pausar() {
        synchronized (travaPausa) {
            if (pausada || motivoDoFim != null) {
                return false;                       // já pausada, ou a partida já acabou
            }
            pausada = true;
            Relogio r = relogio;
            if (r != null && pensando) {
                corPausada = r.getCorrendo();       // lembra de quem era a vez...
                r.parar();                          // ...e para o relógio
            }
            return true;
        }
    }

    /** Continua a partida pausada: o relógio volta a correr para quem estava pensando. */
    public void retomar() {
        synchronized (travaPausa) {
            if (!pausada) {
                return;
            }
            pausada = false;
            Relogio r = relogio;
            if (r != null && pensando && corPausada != null) {
                r.ligar(corPausada);
            }
            corPausada = null;
            travaPausa.notifyAll();                 // acorda a partida, se ela estava esperando
        }
    }

    public boolean isPausada() {
        return pausada;
    }

    /** Se a partida estiver pausada, "dorme" aqui até alguém chamar retomar() (ou parar()). */
    private void esperarSePausada() {
        synchronized (travaPausa) {
            while (pausada && !interrompida) {
                try {
                    travaPausa.wait();              // solta a trava e dorme até um notifyAll()
                } catch (InterruptedException e) {
                    interrompida = true;
                }
            }
        }
    }

    // ================= O jogo =================

    /** Joga a partida até o fim e devolve o resultado (ou null, se foi interrompida). */
    public Resultado jogar() {
        avisarOuvinte();

        while (!interrompida) {
            if (mostrar) {
                tabuleiro.imprimir();
            }

            Resultado fim = verificarFim();
            if (fim != null) {
                resultado = fim;
                if (mostrar) {
                    System.out.println("\n*** " + motivoDoFim + " ***");
                }
                avisarOuvinte();
                return fim;
            }

            if (mostrar && GeradorLances.emXeque(tabuleiro)) {
                System.out.println(">>> XEQUE! <<<");
            }

            esperarSePausada();                     // pausado? ninguém começa a pensar
            if (interrompida) {
                break;
            }

            Jogador daVez = getJogadorDaVez();
            Cor cor = tabuleiro.getVez();
            long inicio = System.currentTimeMillis();

            // Avisa quanto tempo o jogador tem (-1 = sem relógio): a IA usa isso para se organizar
            daVez.informarTempo(relogio != null ? relogio.restante(cor) : -1);

            Thread juiz = ligarRelogio(cor);
            Lance lance = daVez.escolherLance(tabuleiro);
            desligarRelogio(juiz);

            // O tempo acabou? (vale mesmo se o lance chegou: chegou tarde demais)
            if (relogio != null && relogio.restante(cor) <= 0) {
                resultado = perdaPorTempo(cor);
                if (mostrar) {
                    System.out.println("\n*** " + motivoDoFim + " ***");
                }
                avisarOuvinte();
                return resultado;
            }

            esperarRestoDaPausa(inicio);
            esperarSePausada();                     // lance feito durante a pausa só entra ao voltar
            if (interrompida || lance == null) {
                break;
            }

            String notacao = registrarLance(lance);
            if (relogio != null) {
                relogio.adicionarIncremento(cor);
            }
            if (mostrar) {
                System.out.println(daVez.nome() + " jogou: " + notacao + "\n");
            }
            avisarOuvinte();
        }

        motivoDoFim = "Partida interrompida";
        return null;
    }

    // ================= Relógio =================

    /**
     * Liga o relógio de "cor" e cria o "juiz": uma thread que dorme até o tempo acabar.
     * Se acordar e o relógio ainda estiver correndo, interrompe quem está pensando.
     */
    private Thread ligarRelogio(Cor cor) {
        Relogio r = relogio;
        if (r == null) {
            return null;
        }
        synchronized (travaPausa) {
            pensando = true;
            if (pausada) {
                corPausada = cor;                   // pausaram bem agora: liga só quando retomar
            } else {
                r.ligar(cor);
            }
        }
        Thread quemPensa = Thread.currentThread();

        Thread juiz = new Thread(() -> {
            try {
                long falta;
                while ((falta = r.restante(cor)) > 0) {
                    Thread.sleep(falta + 1);        // com o relógio pausado, só dorme de novo
                }
                if (r.getCorrendo() == cor) {
                    quemPensa.interrupt();          // acabou o tempo: acorda o humano (ou a IA)
                }
            } catch (InterruptedException e) {
                // o lance foi feito a tempo e o juiz foi dispensado: nada a fazer
            }
        });
        juiz.setDaemon(true);
        juiz.start();
        return juiz;
    }

    private void desligarRelogio(Thread juiz) {
        if (relogio == null) {
            return;
        }
        synchronized (travaPausa) {
            relogio.parar();    // PRIMEIRO para o relógio (assim o juiz vê que não está mais correndo)...
            pensando = false;
            corPausada = null;
        }
        juiz.interrupt();       // ...DEPOIS dispensa o juiz
    }

    /** O tempo de "perdedor" acabou. Pela regra oficial, só perde se o outro puder dar mate. */
    private Resultado perdaPorTempo(Cor perdedor) {
        Cor vencedora = perdedor.oposta();
        Jogador vencedor = (vencedora == Cor.BRANCO) ? brancas : pretas;
        if (!podeDarMate(vencedora)) {
            motivoDoFim = "Tempo esgotado, mas " + vencedor.nome() + " não tem material para dar mate: empate";
            return Resultado.EMPATE;
        }
        motivoDoFim = "Tempo esgotado! Vitória de " + vencedor.nome();
        return (vencedora == Cor.BRANCO) ? Resultado.VITORIA_BRANCAS : Resultado.VITORIA_PRETAS;
    }

    /** Só o rei, ou rei + UMA peça menor: com isso não dá para dar mate. */
    private boolean podeDarMate(Cor cor) {
        int pecasMenores = 0;
        for (int casa = 0; casa < 64; casa++) {
            Peca p = tabuleiro.get(casa);
            if (p == null || p.cor() != cor || p.tipo() == TipoPeca.REI) {
                continue;
            }
            if (p.tipo() == TipoPeca.BISPO || p.tipo() == TipoPeca.CAVALO) {
                pecasMenores++;
            } else {
                return true;    // peão, torre ou dama: dá
            }
        }
        return pecasMenores >= 2;
    }

    // ================= Lances e regras =================

    /** Aplica um lance e anota tudo. Devolve a notação em português. */
    private String registrarLance(Lance lance) {
        // A notação precisa da posição de ANTES do lance
        String notacaoIngles = NotacaoAlgebrica.san(tabuleiro, lance, false);
        String notacaoPortugues = NotacaoAlgebrica.san(tabuleiro, lance, true);

        tabuleiro = tabuleiro.aplicar(lance);
        ultimoLance = lance;
        historico.add(lance);
        lancesIngles.add(notacaoIngles);
        lancesPortugues.add(notacaoPortugues);
        registrarPosicao();
        return notacaoPortugues;
    }

    /** Se a IA pensou mais rápido que a pausa, espera o tempo que falta. */
    private void esperarRestoDaPausa(long inicio) {
        long falta = pausaEntreLancesMs - (System.currentTimeMillis() - inicio);
        if (falta > 0) {
            try {
                Thread.sleep(falta);
            } catch (InterruptedException e) {
                interrompida = true;
            }
        }
    }

    private void avisarOuvinte() {
        if (ouvinte != null) {
            ouvinte.aoAtualizar(this);
        }
    }

    /** Conta quantas vezes cada posição já apareceu (para a repetição tripla). */
    private void registrarPosicao() {
        String chave = tabuleiro.chavePosicao();
        repeticoes.put(chave, repeticoes.getOrDefault(chave, 0) + 1);
    }

    /** Devolve o resultado se a partida acabou, ou null se ela continua. */
    private Resultado verificarFim() {
        if (GeradorLances.legais(tabuleiro).isEmpty()) {
            if (GeradorLances.emXeque(tabuleiro)) {
                Cor vencedora = tabuleiro.getVez().oposta();
                Jogador vencedor = (vencedora == Cor.BRANCO) ? brancas : pretas;
                motivoDoFim = "Xeque-mate! Vitória de " + vencedor.nome();
                return (vencedora == Cor.BRANCO) ? Resultado.VITORIA_BRANCAS : Resultado.VITORIA_PRETAS;
            }
            motivoDoFim = "Empate por afogamento";
            return Resultado.EMPATE;
        }
        if (repeticoes.get(tabuleiro.chavePosicao()) >= 3) {
            motivoDoFim = "Empate por repetição tripla";
            return Resultado.EMPATE;
        }
        if (tabuleiro.getMeiosLancesSemProgresso() >= 100) {
            motivoDoFim = "Empate pela regra dos 50 lances";
            return Resultado.EMPATE;
        }
        if (materialInsuficiente()) {
            motivoDoFim = "Empate por material insuficiente";
            return Resultado.EMPATE;
        }
        return null;
    }

    /** Só reis, ou reis + UM bispo/cavalo no total: impossível dar mate. */
    private boolean materialInsuficiente() {
        int pecasMenores = 0;
        for (int casa = 0; casa < 64; casa++) {
            Peca p = tabuleiro.get(casa);
            if (p == null || p.tipo() == TipoPeca.REI) {
                continue;
            }
            if (p.tipo() == TipoPeca.BISPO || p.tipo() == TipoPeca.CAVALO) {
                pecasMenores++;
            } else {
                return false;   // peão, torre ou dama: ainda dá para dar mate
            }
        }
        return pecasMenores <= 1;
    }

    // ================= Consultas =================

    public Tabuleiro getTabuleiro() {
        return tabuleiro;
    }

    /** A posição de onde a partida começou. */
    public Tabuleiro getPosicaoInicial() {
        return posicaoInicial;
    }

    /** Cópia (imutável) de todos os lances jogados até agora. */
    public List<Lance> getHistorico() {
        return List.copyOf(historico);
    }

    public Lance getUltimoLance() {
        return ultimoLance;
    }

    /** null enquanto a partida está em andamento. */
    public String getMotivoDoFim() {
        return motivoDoFim;
    }

    /** null enquanto a partida está em andamento (ou se foi interrompida). */
    public Resultado getResultado() {
        return resultado;
    }

    public int getNumeroDeLances() {
        return historico.size();
    }

    /** Cópia da lista de lances em notação algébrica ("Nf3" ou "Cf3"). */
    public List<String> getLancesEmNotacao(boolean portugues) {
        return List.copyOf(portugues ? lancesPortugues : lancesIngles);
    }

    public Jogador getJogadorDaVez() {
        return (tabuleiro.getVez() == Cor.BRANCO) ? brancas : pretas;
    }

    public Jogador getBrancas() {
        return brancas;
    }

    public Jogador getPretas() {
        return pretas;
    }
}