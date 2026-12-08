package com.lld.tictactoe;

import com.lld.tictactoe.entities.Board;
import com.lld.tictactoe.entities.Game;
import com.lld.tictactoe.entities.Player;
import com.lld.tictactoe.enums.Symbol;
import com.lld.tictactoe.observer.ConsoleObserver;

public class Main {
    public static void main(String[] args) {
        Player alice = new Player("Alice", Symbol.X);
        Player bob = new Player("Bob", Symbol.O);

        // --- Game 1: X wins via row ---
        System.out.println("=== GAME 1: X wins row ===");
        Game game1 = new Game(alice, bob);
        game1.subscribe(new ConsoleObserver());

        game1.makeMove(0, 0); // X
        game1.makeMove(1, 0); // O
        game1.makeMove(0, 1); // X
        game1.makeMove(1, 1); // O
        game1.makeMove(0, 2); // X wins row 0
        printBoard(game1);
        System.out.println("Status: " + game1.getStatus());

        // --- Game 2: Draw ---
        System.out.println("\n=== GAME 2: Draw ===");
        Game game2 = new Game(alice, bob);
        game2.subscribe(new ConsoleObserver());

        game2.makeMove(0, 0); // X
        game2.makeMove(0, 1); // O
        game2.makeMove(0, 2); // X
        game2.makeMove(1, 0); // O
        game2.makeMove(1, 1); // X
        game2.makeMove(2, 0); // O
        game2.makeMove(1, 2); // X
        game2.makeMove(2, 2); // O
        game2.makeMove(2, 1); // X -- board full, no winner
        printBoard(game2);
        System.out.println("Status: " + game2.getStatus());

        // --- Game 3: Undo (uses V2 which pushes to move history) ---
        System.out.println("\n=== GAME 3: Undo ===");
        Game game3 = new Game(alice, bob);
        game3.subscribe(new ConsoleObserver());

        game3.makeMoveV2(0, 0); // X
        game3.makeMoveV2(1, 1); // O
        game3.makeMoveV2(0, 1); // X
        game3.makeMoveV2(2, 2); // O
        game3.makeMoveV2(0, 2); // X wins row 0
        System.out.println("Status: " + game3.getStatus());

        // Undo the winning move -- game resumes
        game3.undo();
        System.out.println("After undo, status: " + game3.getStatus());
        System.out.println("Current player: " + game3.getCurrentPlayer().getName());
        printBoard(game3);

        // X plays differently
        game3.makeMoveV2(2, 0); // X at different spot
        System.out.println("Status: " + game3.getStatus());

        // Multiple undos
        game3.undo(); // undo X at (2,0)
        game3.undo(); // undo O at (2,2)
        System.out.println("After 2 more undos:");
        printBoard(game3);
        System.out.println("Current player: " + game3.getCurrentPlayer().getName());

        // --- Edge cases ---
        System.out.println("\n=== EDGE CASES ===");
        Game game4 = new Game(alice, bob);
        System.out.println("Undo on empty: " + game4.undo());
        game4.makeMove(0, 0);
        System.out.println("Place on occupied: " + game4.makeMove(0, 0));
    }

    private static void printBoard(Game game) {
        Board board = game.getBoard();
        for (int r = 0; r < board.getSize(); r++) {
            for (int c = 0; c < board.getSize(); c++) {
                Symbol s = board.getSymbol(r, c);
                if (s == Symbol.EMPTY) System.out.print(". ");
                else System.out.print(s + " ");
            }
            System.out.println();
        }
    }
}

