package com.lld.tictactoe.entities;

import com.lld.tictactoe.enums.Symbol;

/**
 * O(1) win detection using row/col/diagonal counters.
 * X adds +1, O adds -1. If any counter reaches +size -> X wins, -size -> O wins.
 */
public class WinTracker {
    private final int[] rowCounts;      // sum per row
    private final int[] colCounts;      // sum per column
    private int diagCount;              // main diagonal: cells where row == col
    private int antiDiagCount;          // anti diagonal: cells where row + col == size - 1
    private final int boardSize;        // win threshold: counter must reach +/- this value

    public WinTracker(int boardSize) {
        this.boardSize = boardSize;
        this.rowCounts = new int[boardSize];
        this.colCounts = new int[boardSize];
        this.diagCount = 0;
        this.antiDiagCount = 0;
    }

    // X contributes +1, O contributes -1
    private int delta(Symbol symbol) {
        return symbol == Symbol.X ? 1 : -1;
    }

    // add delta to every counter this cell belongs to
    public void recordMove(int row, int col, Symbol symbol) {
        int d = delta(symbol);
        rowCounts[row] += d;
        colCounts[col] += d;
        if (row == col) diagCount += d;                     // on main diagonal
        if (row + col == boardSize - 1) antiDiagCount += d; // on anti diagonal
    }

    // reverse of recordMove -- subtract instead of add
    public void undoMove(int row, int col, Symbol symbol) {
        int d = delta(symbol);
        rowCounts[row] -= d;
        colCounts[col] -= d;
        if (row == col) diagCount -= d;
        if (row + col == boardSize - 1) antiDiagCount -= d;
    }

    // only check counters affected by the last move -- O(1)
    public Symbol checkWin(int row, int col) {
        // win on the row?
        if (Math.abs(rowCounts[row]) == boardSize)
            return rowCounts[row] > 0 ? Symbol.X : Symbol.O;
        // win on the col?
        if (Math.abs(colCounts[col]) == boardSize)
            return colCounts[col] > 0 ? Symbol.X : Symbol.O;
        // win on the main diagonal?
        if (row == col && Math.abs(diagCount) == boardSize)
            return diagCount > 0 ? Symbol.X : Symbol.O;
        // win on the anti diagonal?
        if (row + col == boardSize - 1 && Math.abs(antiDiagCount) == boardSize)
            return antiDiagCount > 0 ? Symbol.X : Symbol.O;
        return Symbol.EMPTY; // no win
    }
}

