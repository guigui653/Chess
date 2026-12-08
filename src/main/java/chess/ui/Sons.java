package chess.ui;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/** Efeitos sonoros do jogo, sintetizados na hora: nenhum arquivo de áudio é necessário. */
public final class Sons {

    public enum Som { MOVER, CAPTURAR, ROQUE, XEQUE, FIM }

    private static final float TAXA = 44_100f;              // amostras por segundo (qualidade de CD)
    private static final Random ALEATORIO = new Random();
    private static final Map<Som, Clip> CLIPS = new EnumMap<>(Som.class);

    private static volatile boolean ligado = true;
    private static boolean carregado = false;

    private Sons() {
    }

    public static void setLigado(boolean valor) {
        ligado = valor;
    }

    /** Toca um som. Se o computador não tiver áudio, simplesmente não faz nada. */
    public static synchronized void tocar(Som som) {
        if (!ligado) {
            return;
        }
        carregar();
        Clip clip = CLIPS.get(som);
        if (clip == null) {
            return;
        }
        clip.stop();
        clip.setFramePosition(0);      // "rebobina" para o começo
        clip.start();                  // toca em segundo plano: não trava a tela
    }

    // ================= Criação dos sons (só na primeira vez) =================

    private static void carregar() {
        if (carregado) {
            return;
        }
        carregado = true;
        try {
            criar(Som.MOVER, tom(520, 70, 0.35, 0.6));
            criar(Som.CAPTURAR, tom(260, 120, 0.6, 0.9));
            criar(Som.ROQUE, juntar(tom(520, 60, 0.35, 0.6), silencio(70), tom(470, 60, 0.35, 0.6)));
            criar(Som.XEQUE, juntar(tom(880, 90, 0.05, 0.5), tom(1175, 140, 0.05, 0.5)));
            criar(Som.FIM, juntar(tom(523, 160, 0, 0.45), tom(659, 160, 0, 0.45), tom(784, 320, 0, 0.5)));
        } catch (Exception e) {
            CLIPS.clear();             // sem placa de som (ou ocupada): o jogo continua, só que mudo
            System.err.println("Som desativado: " + e.getMessage());
        }
    }

    /**
     * Gera uma "batida" com tom e chiado.
     * @param frequencia em Hz: maior = mais agudo
     * @param ms         duração
     * @param ruido      0 = nota pura, 1 = só chiado
     * @param volume     0 a 1
     */
    private static double[] tom(double frequencia, int ms, double ruido, double volume) {
        int n = (int) (TAXA * ms / 1000);
        double[] amostras = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / TAXA;                                         // tempo em segundos
            double ataque = Math.min(1.0, t / 0.002);                    // sobe em 2 ms (evita um "estalo")
            double decaimento = Math.exp(-t * 5000.0 / ms);              // depois cai rapidinho
            double onda = Math.sin(2 * Math.PI * frequencia * t);
            double chiado = ALEATORIO.nextDouble() * 2 - 1;              // número aleatório entre -1 e 1
            amostras[i] = volume * ataque * decaimento * ((1 - ruido) * onda + ruido * chiado);
        }
        return amostras;
    }

    private static double[] silencio(int ms) {
        return new double[(int) (TAXA * ms / 1000)];                     // um array novo já vem cheio de zeros
    }

    /** Cola vários pedaços de som, um depois do outro. */
    private static double[] juntar(double[]... partes) {
        int total = 0;
        for (double[] p : partes) {
            total += p.length;
        }
        double[] resultado = new double[total];
        int posicao = 0;
        for (double[] p : partes) {
            System.arraycopy(p, 0, resultado, posicao, p.length);
            posicao += p.length;
        }
        return resultado;
    }

    /** Converte as amostras (-1 a 1) em bytes de áudio de 16 bits e prepara um Clip para tocar. */
    private static void criar(Som som, double[] amostras) throws Exception {
        byte[] bytes = new byte[amostras.length * 2];
        for (int i = 0; i < amostras.length; i++) {
            double limitado = Math.max(-1.0, Math.min(1.0, amostras[i]));
            short valor = (short) (limitado * Short.MAX_VALUE);
            bytes[2 * i] = (byte) valor;                // byte "de baixo"
            bytes[2 * i + 1] = (byte) (valor >> 8);     // byte "de cima"
        }
        AudioFormat formato = new AudioFormat(TAXA, 16, 1, true, false);   // 16 bits, mono, com sinal, little-endian
        Clip clip = AudioSystem.getClip();
        clip.open(formato, bytes, 0, bytes.length);
        CLIPS.put(som, clip);
    }
}