package chess;

import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.NotacaoAlgebrica;
import chess.modelo.Tabuleiro;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lê e escreve partidas no formato PGN, o padrão mundial do xadrez. */
public final class Pgn {

    private static final int LARGURA_MAXIMA = 80;   // o padrão PGN recomenda linhas de até 80 caracteres

    /** Uma tag do cabeçalho: [Nome "valor"] */
    private static final Pattern TAG = Pattern.compile("\\[(\\w+)\\s+\"(.*)\"\\]");

    /** O resultado da leitura de um arquivo PGN. */
    public record PartidaCarregada(Map<String, String> tags, Tabuleiro posicaoInicial,
                                   List<Lance> lances, String resultado) {
    }

    private Pgn() {
    }

    // =====================================================================
    //                              ESCREVER
    // =====================================================================

    public static String gerar(Partida partida) {
        return gerar(partida, Map.of());
    }

    /**
     * Gera o PGN da partida.
     * @param tagsExtras tags a mais, depois das 7 obrigatórias (ex.: informações para retomar a partida)
     */
    public static String gerar(Partida partida, Map<String, String> tagsExtras) {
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

        // ----- Tags extras (outros programas simplesmente ignoram as que não conhecem) -----
        for (Map.Entry<String, String> extra : tagsExtras.entrySet()) {
            tag(sb, extra.getKey(), extra.getValue());
        }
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

    // =====================================================================
    //                                LER
    // =====================================================================

    /**
     * Lê o texto de um PGN (a primeira partida do arquivo).
     * @throws IllegalArgumentException se algum lance não puder ser interpretado
     */
    public static PartidaCarregada ler(String texto) {
        Map<String, String> tags = new LinkedHashMap<>();
        StringBuilder corpo = new StringBuilder();
        boolean comecaramOsLances = false;

        // ----- 1) Separa as tags do corpo (os lances) -----
        for (String linha : texto.split("\\R")) {          // \R = qualquer tipo de quebra de linha
            linha = linha.trim();
            if (linha.startsWith("[")) {
                if (comecaramOsLances) {
                    break;                                  // começou a SEGUNDA partida do arquivo: para
                }
                Matcher m = TAG.matcher(linha);
                if (m.matches()) {
                    tags.put(m.group(1), m.group(2).replace("\\\"", "\"").replace("\\\\", "\\"));
                }
            } else if (!linha.isEmpty() && !linha.startsWith("%")) {
                comecaramOsLances = true;
                int pontoEVirgula = linha.indexOf(';');     // ";" = comentário até o fim da linha
                corpo.append(pontoEVirgula >= 0 ? linha.substring(0, pontoEVirgula) : linha).append(' ');
            }
        }

        // ----- 2) Posição inicial: a padrão, ou a da tag [FEN], se existir -----
        Tabuleiro posicaoInicial = tags.containsKey("FEN")
                ? Tabuleiro.deFen(tags.get("FEN"))
                : Tabuleiro.posicaoInicial();

        // ----- 3) Interpreta cada "palavra" do corpo -----
        String limpo = removerComentariosEVariantes(corpo.toString());
        List<Lance> lances = new ArrayList<>();
        String resultado = "*";
        Tabuleiro t = posicaoInicial;

        for (String palavra : limpo.split("\\s+")) {
            if (palavra.equals("1-0") || palavra.equals("0-1") || palavra.equals("1/2-1/2") || palavra.equals("*")) {
                resultado = palavra;
                continue;
            }
            String lanceTexto = palavra.replaceAll("^\\d+\\.+", "");   // tira "12." ou "12..." do começo
            if (lanceTexto.isEmpty() || lanceTexto.startsWith("$")) {
                continue;                                               // era só um número, ou uma anotação $1
            }

            Lance lance = encontrarLance(t, lanceTexto);
            if (lance == null) {
                int numero = lances.size() / 2 + 1;
                throw new IllegalArgumentException(
                        "Lance inválido no lance " + numero + ": \"" + lanceTexto + "\"");
            }
            lances.add(lance);
            t = t.aplicar(lance);
        }

        return new PartidaCarregada(tags, posicaoInicial, List.copyOf(lances), resultado);
    }

    /** O truque: gera a notação de cada lance legal e procura a que bate com o texto. */
    private static Lance encontrarLance(Tabuleiro t, String texto) {
        String procurado = normalizar(texto);
        for (Lance lance : GeradorLances.legais(t)) {
            if (normalizar(NotacaoAlgebrica.san(t, lance, false)).equals(procurado)) {
                return lance;
            }
        }
        return null;
    }

    /** Deixa as duas notações "comparáveis": tira xeque, anotações e variações de escrita. */
    private static String normalizar(String san) {
        return san
                .replace("0-0-0", "O-O-O")     // alguns programas escrevem o roque com zeros
                .replace("0-0", "O-O")
                .replaceAll("[+#!?=]", "");     // tira +, #, !, ?, e o "=" da promoção (e8=Q == e8Q)
    }

    /** Remove { comentários } e ( variantes ), inclusive variantes dentro de variantes. */
    private static String removerComentariosEVariantes(String texto) {
        StringBuilder sb = new StringBuilder();
        int nivelVariante = 0;
        boolean emComentario = false;

        for (char c : texto.toCharArray()) {
            if (emComentario) {
                if (c == '}') emComentario = false;
            } else if (c == '{') {
                emComentario = true;
            } else if (c == '(') {
                nivelVariante++;
            } else if (c == ')') {
                nivelVariante--;
            } else if (nivelVariante == 0) {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}