package chess;

import chess.jogadores.Jogador;
import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Peca;
import chess.modelo.Tabuleiro;
import chess.modelo.TipoPeca;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Controla uma partida do início ao fim: turnos, regras de término e histórico. */
public class Partida {

    /** Os três resultados possíveis de uma partida de xadrez. */
    public enum Resultado { VITORIA_BRANCAS, VITORIA_PRETAS, EMPATE }

    private final Jogador brancas;
    private final Jogador pretas;
    private final boolean mostrar;

    private Tabuleiro tabuleiro = Tabuleiro.posicaoInicial();
    private final List<Lance> historico = new ArrayList<>();
    private final Map<String, Integer> repeticoes = new HashMap<>();
    private String motivoDoFim;

    /** @param mostrar se true, imprime o tabuleiro e os lances; se false, joga em silêncio */
    public Partida(Jogador brancas, Jogador pretas, boolean mostrar) {
        this.brancas = brancas;
        this.pretas = pretas;
        this.mostrar = mostrar;
    }

    /** Joga a partida inteira e devolve o resultado. */
    public Resultado jogar() {
        registrarPosicao();

        while (true) {
            if (mostrar) {
                tabuleiro.imprimir();
            }

            Resultado fim = verificarFim();
            if (fim != null) {
                if (mostrar) {
                    System.out.println("\n*** " + motivoDoFim + " ***");
                }
                return fim;
            }

            if (mostrar && GeradorLances.emXeque(tabuleiro)) {
                System.out.println(">>> XEQUE! <<<");
            }

            Jogador daVez = (tabuleiro.getVez() == Cor.BRANCO) ? brancas : pretas;
            Lance lance = daVez.escolherLance(tabuleiro);
            if (mostrar) {
                System.out.println(daVez.nome() + " jogou: " + lance + "\n");
            }

            tabuleiro = tabuleiro.aplicar(lance);
            historico.add(lance);
            registrarPosicao();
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

    public String getMotivoDoFim() {
        return motivoDoFim;
    }

    public int getNumeroDeLances() {
        return historico.size();
    }
}