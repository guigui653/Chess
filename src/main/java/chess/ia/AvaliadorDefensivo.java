package chess.ia;

import chess.modelo.Cor;
import chess.modelo.GeradorLances;
import chess.modelo.Peca;
import chess.modelo.Tabuleiro;
import chess.modelo.TipoPeca;

/** Personalidade defensiva: mantém peças perto do próprio rei e odeia inimigos por perto. */
public class AvaliadorDefensivo extends AvaliadorEquilibrado {

    @Override
    protected int bonusPersonalidade(Tabuleiro t, Cor minhaCor) {
        int meuRei = t.casaDoRei(minhaCor);
        int bonus = 0;

        for (int casa = 0; casa < 64; casa++) {
            Peca p = t.get(casa);
            if (p == null || p.tipo() == TipoPeca.REI) {
                continue;
            }
            if (distancia(casa, meuRei) > 2) {
                continue;   // só importa o que está perto do meu rei
            }
            if (p.cor() == minhaCor) {
                bonus += (p.tipo() == TipoPeca.PEAO) ? 15 : 10;   // escudo de proteção
            } else {
                bonus -= 25;                                       // inimigo perto do meu rei: perigo!
            }
        }

        // Estar em xeque é péssimo para quem defende
        if (t.getVez() == minhaCor && GeradorLances.emXeque(t)) {
            bonus -= 40;
        }
        return bonus;
    }
}