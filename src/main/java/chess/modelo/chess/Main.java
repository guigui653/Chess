package chess.modelo.chess;

import chess.modelo.Cor;
import chess.modelo.Peca;
import chess.modelo.TipoPeca;

public class Main {
    public static void main(String[] args) {
        Peca cavaloPreto = new Peca(TipoPeca.CAVALO, Cor.PRETO);
        Peca damaBranca = new Peca(TipoPeca.DAMA, Cor.BRANCO);

        System.out.println(cavaloPreto);
        System.out.println("Símbolo: " + cavaloPreto.simbolo() + " / " + damaBranca.simbolo());
        System.out.println("A dama vale " + damaBranca.tipo().getValor());

        // Todos os tipos de peça, um por um:
        for (TipoPeca tipo : TipoPeca.values()) {
            System.out.println(tipo + " vale " + tipo.getValor());
        }

        // Igualdade criada automaticamente pelo record:
        Peca outroCavaloPreto = new Peca(TipoPeca.CAVALO, Cor.PRETO);
        System.out.println("São iguais? " + cavaloPreto.equals(outroCavaloPreto));
    }
}