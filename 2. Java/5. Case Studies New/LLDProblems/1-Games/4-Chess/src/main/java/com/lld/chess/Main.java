package com.lld.chess;

/*
 * Domain Notes:
 *   Game orchestrates a chess match. Board is 8x8 grid of Cells.
 *   Piece hierarchy: abstract Piece -> King, Queen, Rook, Bishop, Knight, Pawn.
 *   Move validation: piece valid moves + can't move into check.
 *   Check/Checkmate/Stalemate detection after each move.
 *   Undo via MoveRecord stack (Command Pattern).
 *   Tournament: manages players, games, ELO-like rankings.
 */

import com.lld.chess.entities.*;
import com.lld.chess.enums.*;
import com.lld.chess.observer.ConsoleObserver;
import com.lld.chess.pieces.Piece;

public class Main {
    public static void main(String[] args) {
        // --- Tournament setup ---
        Tournament tournament = new Tournament("Club Championship");
        Player magnus = new Player("P1", "Magnus", 2800);
        Player hikaru = new Player("P2", "Hikaru", 2750);
        Player levy = new Player("P3", "Levy", 2400);
        tournament.registerPlayer(magnus);
        tournament.registerPlayer(hikaru);
        tournament.registerPlayer(levy);

        System.out.println("=== GAME 1: Scholar's Mate (4-move checkmate) ===");
        Game game1 = tournament.createGame("P1", "P2");
        game1.subscribe(new ConsoleObserver());

        game1.makeMove(6, 4, 4, 4); // e2 -> e4
        game1.makeMove(1, 4, 3, 4); // e7 -> e5
        game1.makeMove(7, 5, 4, 2); // Bf1 -> c4
        game1.makeMove(1, 1, 2, 1); // b7 -> b6 (weak move)
        game1.makeMove(7, 3, 3, 7); // Qd1 -> h5
        game1.makeMove(1, 0, 2, 0); // a7 -> a6 (ignores threat)
        game1.makeMove(3, 7, 1, 5); // Qh5 -> f7 checkmate!

        System.out.println("Status: " + game1.getStatus());
        printBoard(game1);
        tournament.recordResult(game1, game1.getStatus());

        System.out.println("\n=== GAME 2: Basic moves + capture + undo ===");
        Game game2 = tournament.createGame("P2", "P3");
        game2.subscribe(new ConsoleObserver());

        game2.makeMove(6, 4, 4, 4); // e2 -> e4
        game2.makeMove(1, 3, 3, 3); // d7 -> d5
        game2.makeMove(4, 4, 3, 3); // e4 captures d5
        System.out.println("After capture:");
        printBoard(game2);

        // undo the capture
        game2.undo();
        System.out.println("After undo:");
        printBoard(game2);

        // --- Illegal move test ---
        System.out.println("\n=== EDGE CASES ===");
        Game game3 = new Game(new Player("P4", "Test1"), new Player("P5", "Test2"));
        System.out.println("Move empty cell: " + game3.makeMove(4, 4, 5, 4));
        System.out.println("Move opponent piece: " + game3.makeMove(1, 0, 2, 0)); // black pawn, but white's turn
        System.out.println("Invalid knight move: " + game3.makeMove(7, 1, 6, 1)); // knight can't go there

        // --- Tournament standings ---
        System.out.println("\n=== STANDINGS ===");
        for (Player p : tournament.getStandings()) {
            System.out.println(p);
        }
    }

    private static void printBoard(Game game) {
        Board board = game.getBoard();
        System.out.println("  a b c d e f g h");
        for (int r = 0; r < Board.SIZE; r++) {
            System.out.print((8 - r) + " ");
            for (int c = 0; c < Board.SIZE; c++) {
                Cell cell = board.getCell(r, c);
                if (cell.isEmpty()) {
                    System.out.print(". ");
                } else {
                    Piece p = cell.getPiece();
                    char ch = switch (p.getType()) {
                        case KING -> 'K';
                        case QUEEN -> 'Q';
                        case ROOK -> 'R';
                        case BISHOP -> 'B';
                        case KNIGHT -> 'N';
                        case PAWN -> 'P';
                    };
                    // lowercase for black
                    if (p.getColor() == Color.BLACK) ch = Character.toLowerCase(ch);
                    System.out.print(ch + " ");
                }
            }
            System.out.println();
        }
    }
}
