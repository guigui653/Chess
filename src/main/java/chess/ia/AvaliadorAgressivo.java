package chess.ia;

import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Peca;
import chess.modelo.Tabuleiro;
import chess.modelo.TipoPeca;

/** Personalidade agressiva: quer as peças perto do rei inimigo e adora dar xeque. */
public class AvaliadorAgressivo extends AvaliadorEquilibrado {

    @Override
    protected int bonusPersonalidade(Tabuleiro t, Cor minhaCor) {
        int reiInimigo = t.casaDoRei(minhaCor.oposta());
        int bonus = 0;

        for (int casa = 0; casa < 64; casa++) {
            Peca p = t.get(casa);
            if (p == null || p.cor() != minhaCor) {
                continue;
            }
            if (p.tipo() == TipoPeca.PEAO || p.tipo() == TipoPeca.REI) {
                continue;   // só as peças de ataque contam
            }
            // Quanto mais perto do rei inimigo, maior o bônus (distância máxima é 7)
            bonus += (7 - distancia(casa, reiInimigo)) * 6;
        }

        // Deixar o adversário em xeque é ótimo para quem ataca
        if (t.getVez() != minhaCor && GeradorLances.emXeque(t)) {
            bonus += 40;
        }
        return bonus;
    }
}