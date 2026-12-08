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

/** Controla uma partida do início ao fim: turnos, regras de término e histórico. */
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

    /** Pede para a partida parar no próximo lance. */
    public void parar() {
        interrompida = true;
    }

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

            Jogador daVez = getJogadorDaVez();
            long inicio = System.currentTimeMillis();
            Lance lance = daVez.escolherLance(tabuleiro);
            esperarRestoDaPausa(inicio);
            if (interrompida || lance == null) {
                break;
            }

            String notacao = registrarLance(lance);
            if (mostrar) {
                System.out.println(daVez.nome() + " jogou: " + notacao + "\n");
            }
            avisarOuvinte();
        }

        motivoDoFim = "Partida interrompida";
        return null;
    }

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