package com.lld.minesweeper;

import com.lld.minesweeper.entities.Board;
import com.lld.minesweeper.entities.Cell;
import com.lld.minesweeper.entities.Game;
import com.lld.minesweeper.enums.CellState;
import com.lld.minesweeper.enums.Difficulty;
import com.lld.minesweeper.enums.GameStatus;
import com.lld.minesweeper.observer.ConsoleObserver;
import com.lld.minesweeper.observer.GameStatisticsObserver;

import java.util.List;

/*
 * Domain Notes:
 *   A Game is the orchestrator for a single MineSweeper session.
 *   A Board is a 2D grid of Cells. Owns mine placement and adjacency calculation.
 *   A Cell knows position, hasMine, adjacentMines, state (HIDDEN/REVEALED/FLAGGED).
 *   Mine placement is lazy -- deferred to first click with safe zone exclusion.
 *   Reveal logic is pluggable via RevealStrategy (default: CascadeRevealStrategy -- BFS flood-fill).
 *   GameStatistics is an observer -- tracks wins/losses across games.
 *   Game-level lock serializes all operations.
 */



public class Main {
    public static void main(String[] args) {
        GameStatisticsObserver stats = new GameStatisticsObserver();

        testFirstClickSafety(stats);
        testCascadeReveal(stats);
        testFlagToggle(stats);
        testCannotRevealFlagged(stats);
        testLossDetection(stats);
        testWinDetection(stats);
        testActionsAfterGameOver(stats);
        testStatisticsAcrossGames(stats);

        System.out.println("\n--- Final Statistics ---");
        System.out.println(stats);
    }

    private static void testFirstClickSafety(GameStatisticsObserver stats) {
        System.out.println("\n--- First Click Safety ---");
        // First click at (0,0) should never be a mine
        Game game = new Game(Difficulty.EASY);
        game.subscribe(stats);
        game.subscribe(new ConsoleObserver());

        List<Cell> revealed = game.reveal(0, 0);
        Cell clicked = game.getBoard().getCell(0, 0);
        System.out.println("First click at (0,0): hasMine=" + clicked.hasMine() + " (should be false)");
        System.out.println("Cells revealed: " + revealed.size());
        System.out.println("Game status: " + game.getGameStatus() + " (should be IN_PROGRESS)");
    }

    private static void testCascadeReveal(GameStatisticsObserver stats) {
        System.out.println("\n--- Cascade Reveal ---");
        // On EASY (9x9, 10 mines), revealing a zero-cell should cascade
        Game game = new Game(Difficulty.EASY);
        game.subscribe(stats);

        List<Cell> revealed = game.reveal(0, 0);
        System.out.println("Revealed " + revealed.size() + " cells from (0,0)");
        System.out.println("If > 1, cascade worked (clicked cell had 0 adjacent mines)");

        // Print a snapshot of the board
        printBoard(game);
    }

    private static void testFlagToggle(GameStatisticsObserver stats) {
        System.out.println("\n--- Flag Toggle ---");
        Game game = new Game(Difficulty.EASY);
        game.subscribe(stats);
        game.reveal(0, 0); // start the game

        // Flag a hidden cell
        boolean flagged = game.toggleFlag(4, 4);
        System.out.println("Flag (4,4): " + flagged + " (should be true)");
        System.out.println("Cell state: " + game.getBoard().getCell(4, 4).getState() + " (should be FLAGGED)");

        // Unflag it
        boolean unflagged = game.toggleFlag(4, 4);
        System.out.println("Unflag (4,4): " + unflagged + " (should be true)");
        System.out.println("Cell state: " + game.getBoard().getCell(4, 4).getState() + " (should be HIDDEN)");
    }

    private static void testCannotRevealFlagged(GameStatisticsObserver stats) {
        System.out.println("\n--- Cannot Reveal Flagged Cell ---");
        Game game = new Game(Difficulty.EASY);
        game.subscribe(stats);
        game.reveal(0, 0); // start

        game.toggleFlag(4, 4); // flag it
        java.util.List<Cell> revealed = game.reveal(4, 4); // try to reveal flagged cell
        System.out.println("Reveal flagged (4,4): revealed " + revealed.size() + " cells (should be 0)");
    }

    private static void testLossDetection(GameStatisticsObserver stats) {
        System.out.println("\n--- Loss Detection ---");
        Game game = new Game(Difficulty.EASY);
        game.subscribe(stats);
        game.reveal(0, 0); // start -- safe

        // Find a mine and reveal it to trigger loss
        Board board = game.getBoard();
        for (int r = 0; r < board.getRows(); r++) {
            for (int c = 0; c < board.getCols(); c++) {
                if (board.getCell(r, c).hasMine()) {
                    System.out.println("Revealing mine at (" + r + "," + c + ")");
                    game.reveal(r, c);
                    System.out.println("Game status: " + game.getGameStatus() + " (should be LOST)");
                    return;
                }
            }
        }
    }

    private static void testWinDetection(GameStatisticsObserver stats) {
        System.out.println("\n--- Win Detection ---");
        Game game = new Game(Difficulty.EASY);
        game.subscribe(stats);
        game.reveal(0, 0); // start

        // Reveal every non-mine cell to win
        Board board = game.getBoard();
        for (int r = 0; r < board.getRows(); r++) {
            for (int c = 0; c < board.getCols(); c++) {
                if (!board.getCell(r, c).hasMine()) {
                    game.reveal(r, c);
                }
                if (game.getGameStatus() == GameStatus.WON) break;
            }
            if (game.getGameStatus() == GameStatus.WON) break;
        }
        System.out.println("Game status: " + game.getGameStatus() + " (should be WON)");
    }

    private static void testActionsAfterGameOver(GameStatisticsObserver stats) {
        System.out.println("\n--- Actions After Game Over ---");
        Game game = new Game(Difficulty.EASY);
        game.subscribe(stats);
        game.reveal(0, 0);

        // Force a loss by finding and revealing a mine
        Board board = game.getBoard();
        for (int r = 0; r < board.getRows(); r++) {
            for (int c = 0; c < board.getCols(); c++) {
                if (board.getCell(r, c).hasMine()) {
                    game.reveal(r, c);
                    break;
                }
            }
            if (game.getGameStatus() == GameStatus.LOST) break;
        }

        // Try actions after game over -- both should fail
        List<Cell> revealed = game.reveal(0, 0);
        System.out.println("Reveal after loss: " + revealed.size() + " cells (should be 0)");
        boolean flagged = game.toggleFlag(0, 0);
        System.out.println("Flag after loss: " + flagged + " (should be false)");
    }

    private static void testStatisticsAcrossGames(GameStatisticsObserver stats) {
        System.out.println("\n--- Statistics Across Games ---");
        System.out.println("Stats so far: " + stats);
        System.out.println("(Should reflect wins and losses from previous tests)");
    }

    //  Board printer 
    private static void printBoard(Game game) {
        Board board = game.getBoard();
        for (int r = 0; r < board.getRows(); r++) {
            for (int c = 0; c < board.getCols(); c++) {
                Cell cell = board.getCell(r, c);
                if (cell.getState() == CellState.FLAGGED) System.out.print("F ");
                else if (cell.getState() == CellState.HIDDEN) System.out.print(". ");
                else if (cell.hasMine()) System.out.print("* ");
                else if (cell.getAdjacentMines() == 0) System.out.print("  ");
                else System.out.print(cell.getAdjacentMines() + " ");
            }
            System.out.println();
        }
    }
}

