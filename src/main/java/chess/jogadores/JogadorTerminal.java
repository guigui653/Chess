package chess.jogadores;

import chess.modelo.GeradorLances;
import chess.modelo.Lance;
import chess.modelo.TipoPeca;
import chess.modelo.Tabuleiro;

import java.util.List;
import java.util.Scanner;

/** Uma pessoa jogando pelo teclado, digitando lances como "e2e4". */
public class JogadorTerminal implements Jogador {

    private final Scanner teclado = new Scanner(System.in);

    @Override
    public Lance escolherLance(Tabuleiro tabuleiro) {
        List<Lance> legais = GeradorLances.legais(tabuleiro);

        while (true) {
            System.out.print("Seu lance (ex.: e2e4): ");
            String texto = teclado.nextLine().trim().toLowerCase();

            try {
                Lance digitado = Lance.deTexto(texto);
                // Se for promoção e a pessoa não disse a peça, assume dama
                if (digitado.promocao() == null) {
                    Lance comDama = new Lance(digitado.de(), digitado.para(), TipoPeca.DAMA);
                    if (legais.contains(comDama)) {
                        return comDama;
                    }
                }
                if (legais.contains(digitado)) {
                    return digitado;
                }
                System.out.println("Lance ilegal! Tente de novo.");
            } catch (RuntimeException e) {
                System.out.println("Não entendi. Use o formato e2e4 (ou e7e8d para promover a dama).");
            }
        }
    }

    @Override
    public String nome() {
        return "Você";
    }
}