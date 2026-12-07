package chess;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Gera o texto de uma partida no formato PGN, o padrão mundial do xadrez. */
public final class Pgn {

    private static final int LARGURA_MAXIMA = 80;   // o padrão PGN recomenda linhas de até 80 caracteres

    private Pgn() {
    }

    public static String gerar(Partida partida) {
        String resultado = codigoDoResultado(partida.getResultado());
        String data = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy.MM.dd"));

        StringBuilder sb = new StringBuilder();

        // ----- Cabeçalho: as 7 tags obrigatórias -----
        tag(sb, "Event", "Partida casual");
        tag(sb, "Site", "Chess (Java)");
        tag(sb, "Date", data);
        tag(sb, "Round", "-");
        tag(sb, "White", partida.getBrancas().nome());
        tag(sb, "Black", partida.getPretas().nome());
        tag(sb, "Result", resultado);
        sb.append('\n');

        // ----- Lances: "1. e4 e5 2. Nf3 ..." -----
        List<String> lances = partida.getLancesEmNotacao(false);   // PGN é SEMPRE em inglês
        List<String> pedacos = new ArrayList<>();
        for (int i = 0; i < lances.size(); i++) {
            if (i % 2 == 0) {
                pedacos.add((i / 2 + 1) + ". " + lances.get(i));    // lance das brancas leva o número
            } else {
                pedacos.add(lances.get(i));
            }
        }
        pedacos.add(resultado);                                     // o PGN termina com o resultado

        // ----- Quebra as linhas para não passar de 80 caracteres -----
        StringBuilder linha = new StringBuilder();
        for (String pedaco : pedacos) {
            if (linha.length() > 0 && linha.length() + 1 + pedaco.length() > LARGURA_MAXIMA) {
                sb.append(linha).append('\n');
                linha.setLength(0);                                 // esvazia a linha
            }
            if (linha.length() > 0) {
                linha.append(' ');
            }
            linha.append(pedaco);
        }
        sb.append(linha).append('\n');

        return sb.toString();
    }

    private static String codigoDoResultado(Partida.Resultado r) {
        if (r == null) {
            return "*";                     // partida não terminada (ou interrompida)
        }
        return switch (r) {
            case VITORIA_BRANCAS -> "1-0";
            case VITORIA_PRETAS -> "0-1";
            case EMPATE -> "1/2-1/2";
        };
    }

    /** Escreve uma tag: [Nome "valor"]. Aspas dentro do valor precisam de uma barra antes. */
    private static void tag(StringBuilder sb, String nome, String valor) {
        String seguro = valor.replace("\\", "\\\\").replace("\"", "\\\"");
        sb.append('[').append(nome).append(" \"").append(seguro).append("\"]\n");
    }
}