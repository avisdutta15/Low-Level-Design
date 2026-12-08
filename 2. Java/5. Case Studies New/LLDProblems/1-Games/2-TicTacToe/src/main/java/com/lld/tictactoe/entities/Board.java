package com.lld.tictactoe.entities;

import com.lld.tictactoe.enums.Symbol;

public class Board {
    private final Symbol[][] grid;
    private final int size;
    private int filledCells;

    // initialize the board matrix with Symbol.Empty
    public Board(int size) {
        this.size = size;
        this.grid = new Symbol[size][size];
        this.filledCells = 0;
        for (int r = 0; r < size; r++)
            for (int c = 0; c < size; c++)
                grid[r][c] = Symbol.EMPTY;
    }

    public boolean isInBounds(int row, int col) {
        return row >= 0 && row < size && col >= 0 && col < size;
    }

    public Symbol getSymbol(int row, int col) { return grid[row][col]; }

    // returns false if the cell is already occupied. else place and return true.
    public boolean placeSymbol(int row, int col, Symbol symbol) {
        if (grid[row][col] != Symbol.EMPTY) return false;
        grid[row][col] = symbol;
        filledCells++;
        return true;
    }

    public void clearCell(int row, int col) {
        grid[row][col] = Symbol.EMPTY;
        filledCells--;
    }

    /**
     * Simple win check: scans the row, col, and diagonals of the last move.
     * O(n) per call where n = board size. Fine for 3x3.
     */
    public Symbol checkWin(int row, int col) {
        Symbol s = grid[row][col];
        if (s == Symbol.EMPTY) return Symbol.EMPTY;

        // Check row
        boolean win = true;
        for (int c = 0; c < size; c++) if (grid[row][c] != s) { win = false; break; }
        if (win) return s;

        // Check col
        win = true;
        for (int r = 0; r < size; r++) if (grid[r][col] != s) { win = false; break; }
        if (win) return s;

        // Check main diagonal (row == col)
        // "does this cell lie on the main diagonal?" if not then there is no need to check it
        if (row == col) {
            win = true;
            for (int i = 0; i < size; i++) if (grid[i][i] != s) { win = false; break; }
            if (win) return s;
        }

        // Check anti diagonal (row + col == size - 1)
        // "does this cell lie on the anti-diagonal?" if not then there is no need to check it
        if (row + col == size - 1) {
            win = true;
            for (int i = 0; i < size; i++) if (grid[i][size - 1 - i] != s) { win = false; break; }
            if (win) return s;
        }

        return Symbol.EMPTY;
    }

    public boolean isFull() { return filledCells == size * size; }
    public int getSize() { return size; }
}
