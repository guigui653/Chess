package chess.ia;

import chess.jogadores.Jogador;
import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Olha só UM lance à frente e escolhe o que deixa a melhor nota. */
public class IAGananciosa implements Jogador {

    private static final int MATE = 1_000_000;

    private final Avaliador avaliador;

    /** O avaliador é "injetado" de fora: a mesma IA pode ter gostos diferentes. */
    public IAGananciosa(Avaliador avaliador) {
        this.avaliador = avaliador;
    }

    @Override
    public Lance escolherLance(Tabuleiro tabuleiro) {
        Cor minhaCor = tabuleiro.getVez();

        // Embaralha para variar entre lances de nota igual (senão joga sempre igual)
        List<Lance> lances = new ArrayList<>(GeradorLances.legais(tabuleiro));
        Collections.shuffle(lances);

        Lance melhorLance = null;
        int melhorNota = Integer.MIN_VALUE;

        for (Lance lance : lances) {
            Tabuleiro depois = tabuleiro.aplicar(lance);    // "e se eu jogar isso?"
            int nota = notaDaPosicao(depois, minhaCor);
            if (nota > melhorNota) {
                melhorNota = nota;
                melhorLance = lance;
            }
        }
        return melhorLance;
    }

    private int notaDaPosicao(Tabuleiro depois, Cor minhaCor) {
        // Se o lance dá xeque-mate, nada é melhor que isso!
        if (GeradorLances.legais(depois).isEmpty() && GeradorLances.emXeque(depois)) {
            return MATE;
        }
        return avaliador.avaliar(depois, minhaCor);
    }

    @Override
    public String nome() {
        return "IA Gananciosa";
    }
}