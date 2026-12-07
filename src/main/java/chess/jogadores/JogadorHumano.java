package chess.jogadores;

import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Uma pessoa jogando pela janela, com o mouse.
 * A tela "deposita" o lance aqui e a partida (em outra thread) o "retira".
 */
public class JogadorHumano implements Jogador {

    private final BlockingQueue<Lance> caixaDeCorreio = new LinkedBlockingQueue<>();

    /** Chamado pela TELA quando a pessoa termina de escolher um lance. */
    public void entregar(Lance lance) {
        caixaDeCorreio.offer(lance);
    }

    /** Chamado pela PARTIDA: fica esperando até a pessoa clicar. */
    @Override
    public Lance escolherLance(Tabuleiro tabuleiro) {
        caixaDeCorreio.clear();                     // descarta cliques antigos, se houver
        try {
            return caixaDeCorreio.take();           // ⏳ espera aqui até chegar um lance
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();     // repassa o aviso de "pare!"
            return null;                            // partida cancelada
        }
    }

    @Override
    public String nome() {
        return "Você";
    }
}