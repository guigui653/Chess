package chess.ia;

import chess.modelo.Cor;
import chess.modelo.Peca;
import chess.modelo.Tabuleiro;

/** Avalia só pelo material: soma o valor das minhas peças e subtrai o das peças inimigas. */
public class AvaliadorMaterial implements Avaliador {

    @Override
    public int avaliar(Tabuleiro tabuleiro, Cor minhaCor) {
        int nota = 0;
        for (int casa = 0; casa < 64; casa++) {
            Peca p = tabuleiro.get(casa);
            if (p == null) {
                continue;
            }
            int valor = p.tipo().getValor();
            if (p.cor() == minhaCor) {
                nota += valor;
            } else {
                nota -= valor;
            }
        }
        return nota;
    }
}