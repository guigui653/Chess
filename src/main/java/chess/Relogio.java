package chess;

import chess.modelo.Cor;

/**
 * Relógio de xadrez: dois cronômetros, e só um corre por vez.
 * Todos os métodos são "synchronized" porque a partida (uma thread) liga e desliga o relógio
 * enquanto a tela (outra thread) lê o tempo para mostrar.
 */
public class Relogio {

    private final long incrementoMs;
    private long brancasMs;
    private long pretasMs;

    private Cor correndo;           // de quem é o tempo que está correndo; null = parado
    private long inicioDaVez;       // quando o tempo de "correndo" começou a correr

    /**
     * @param tempoMs      tempo inicial de CADA lado
     * @param incrementoMs tempo devolvido a cada lance feito
     */
    public Relogio(long tempoMs, long incrementoMs) {
        this(tempoMs, tempoMs, incrementoMs);
    }

    /** Relógio com tempos diferentes para cada lado (ex.: ao retomar uma partida guardada). */
    public Relogio(long brancasMs, long pretasMs, long incrementoMs) {
        this.brancasMs = brancasMs;
        this.pretasMs = pretasMs;
        this.incrementoMs = incrementoMs;
    }

    /** Começa a correr o tempo de "cor". */
    public synchronized void ligar(Cor cor) {
        parar();
        correndo = cor;
        inicioDaVez = agora();
    }

    /** Para o relógio, descontando o tempo gasto de quem estava correndo. */
    public synchronized void parar() {
        if (correndo == null) {
            return;
        }
        long gasto = agora() - inicioDaVez;
        if (correndo == Cor.BRANCO) {
            brancasMs -= gasto;
        } else {
            pretasMs -= gasto;
        }
        correndo = null;
    }

    /** O bônus por lance feito (o "+2s" do "3 min + 2s"). */
    public synchronized void adicionarIncremento(Cor cor) {
        if (cor == Cor.BRANCO) {
            brancasMs += incrementoMs;
        } else {
            pretasMs += incrementoMs;
        }
    }

    /** Quanto tempo "cor" ainda tem, contando até este exato momento. Pode ser negativo. */
    public synchronized long restante(Cor cor) {
        long guardado = (cor == Cor.BRANCO) ? brancasMs : pretasMs;
        if (cor == correndo) {
            guardado -= agora() - inicioDaVez;
        }
        return guardado;
    }

    /** De quem é o tempo que está correndo (null = relógio parado). */
    public synchronized Cor getCorrendo() {
        return correndo;
    }

    /** Uma cópia PARADA, com o tempo que cada lado tem agora (usada no "Desfazer"). */
    public synchronized Relogio copia() {
        return new Relogio(restante(Cor.BRANCO), restante(Cor.PRETO), incrementoMs);
    }

    /** Milissegundos de um relógio que nunca anda para trás. */
    private static long agora() {
        return System.nanoTime() / 1_000_000;
    }

    /** "4:32", ou "0:07.3" nos últimos 10 segundos (com décimos, como nos sites de xadrez). */
    public static String formatar(long ms) {
        if (ms <= 0) {
            return "0:00";
        }
        long segundos = ms / 1000;
        if (ms < 10_000) {
            return String.format("0:%02d.%d", segundos, (ms % 1000) / 100);
        }
        return String.format("%d:%02d", segundos / 60, segundos % 60);
    }
}