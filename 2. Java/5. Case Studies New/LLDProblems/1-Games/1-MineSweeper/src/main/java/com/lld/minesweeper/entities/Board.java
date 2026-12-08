package com.lld.minesweeper.entities;

import com.lld.minesweeper.enums.CellState;
import com.lld.minesweeper.strategy.CascadeRevealStrategy;
import com.lld.minesweeper.strategy.RevealStrategy;

import java.util.*;

public class Board {
    private final Cell[][] grid;
    private final int rows;
    private final int cols;
    private final int mineCount;
    private boolean minesPlaced;     // used to check if the mines have been placed at the beginning of the game
    private final RevealStrategy revealStrategy;
    private static final int[][] dirs = {
            {-1, -1}, {-1, 0}, {-1, 1},
            {0, -1},           {0, 1},
            {1, -1},  {1, 0},  {1, 1}
    };

    public Board(DifficultyConfig difficultyConfig, RevealStrategy revealStrategy) {
        this.rows = difficultyConfig.getRows();
        this.cols = difficultyConfig.getCols();
        this.mineCount = difficultyConfig.getMineCount();
        this.revealStrategy = revealStrategy != null ? revealStrategy : new CascadeRevealStrategy();
        this.grid = new Cell[rows][cols];
        this.minesPlaced = false;

        // initialize each cell in the grid
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                grid[r][c] = new Cell(r, c);
            }
        }
    }

    public boolean isInBounds(int row, int col) {
        return row >= 0 && row < rows && col >= 0 && col < cols;
    }

    public Cell getCell(int row, int col) {
        return this.grid[row][col];
    }

    public void placeMines(int safeRow, int safeCol) {
        if (this.minesPlaced)
            return;

        // 1. Build a safe zone : the clicked cell + its 8 neighbors
        Set<String> safeZone = new HashSet<>();
        safeZone.add(safeRow + " " + safeCol);
        for (var dir : dirs) {
            int nr = safeRow + dir[0];
            int nc = safeCol + dir[1];
            if (isInBounds(nr, nc))
                safeZone.add(nr + " " + nc);
        }

        // 2. Place mines randomly outside the safe zone
        Random rnd = new Random();
        int placed = 0;
        while (placed < mineCount) {
            int rndRow = rnd.nextInt(rows);
            int rndCol = rnd.nextInt(cols);
            if (!isInBounds(rndRow, rndCol) || safeZone.contains(rndRow + " " + rndCol)) continue;
            grid[rndRow][rndCol].placeMine();
            placed++;
        }

        // 3. Calculate adjacent mines for each cell
        calculateAdjacentMineCounts();
        minesPlaced = true;
    }

    private void calculateAdjacentMineCounts() {

        // for each cell in the grid
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                if (grid[row][col].hasMine()) continue;

                // calculate how many neighbours have mines
                int adjacentMines = 0;
                for (var dir : dirs) {
                    int ngRow = row + dir[0];
                    int ngCol = col + dir[1];
                    if (isInBounds(ngRow, ngCol) && grid[ngRow][ngCol].hasMine())
                        adjacentMines++;
                }
                grid[row][col].setAdjacentMines(adjacentMines);
            }
        }
    }

    public void revealAllMines() {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c].hasMine()) {
                    grid[r][c].reveal();
                }
            }
        }
    }

    /**
     * Win condition: every non-mine cell is REVEALED.
     */
    public boolean areAllNonMinesRevealed() {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!grid[r][c].hasMine() && grid[r][c].getState() != CellState.REVEALED)
                    return false;
            }
        }
        return true;
    }

    public List<Cell> revealCell(int row, int col) {
        return this.revealStrategy.revealCell(this, row, col);
    }

    public int getRows() { return this.rows; }
    public int getCols() { return this.cols; }

}
