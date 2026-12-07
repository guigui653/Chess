package chess.ia;

import chess.jogadores.Jogador;
import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.Tabuleiro;

import java.util.List;
import java.util.Random;

/** A IA mais simples possível: escolhe qualquer lance legal, ao acaso. */
public class IAAleatoria implements Jogador {

    private final Random sorteio = new Random();

    @Override
    public Lance escolherLance(Tabuleiro tabuleiro) {
        List<Lance> lances = GeradorLances.legais(tabuleiro);
        int indice = sorteio.nextInt(lances.size());   // número entre 0 e (tamanho - 1)
        return lances.get(indice);
    }

    @Override
    public String nome() {
        return "IA Aleatória";
    }
}