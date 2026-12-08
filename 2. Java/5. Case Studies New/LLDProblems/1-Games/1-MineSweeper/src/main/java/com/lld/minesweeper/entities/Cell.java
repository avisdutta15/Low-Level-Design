package com.lld.minesweeper.entities;

import com.lld.minesweeper.enums.CellState;

public class Cell {
    private final int row;
    private final int col;
    private CellState state;
    private boolean hasMine;
    private int adjacentMines;

    public Cell(int row, int col){
        this.row = row;
        this.col = col;
        this.state = CellState.HIDDEN;
        this.hasMine = false;
        this.adjacentMines = 0;
    }

    public void placeMine(){
        this.hasMine = true;
    }

    // HIDDEN > REVEALED.
    public boolean reveal(){
        if(this.state != CellState.HIDDEN)
            return false;
        this.state = CellState.REVEALED;
        return true;
    }

    public boolean toggleFlag(){
        // if revealed then we cant we anything
        if(state == CellState.REVEALED) return false;
        state = (state == CellState.FLAGGED) ? CellState.HIDDEN : CellState.FLAGGED;
        return true;
    }

    public int getRow() { return row; }
    public int getCol() { return col; }
    public CellState getState() {return state;}
    public int getAdjacentMines() { return adjacentMines; }
    public void setAdjacentMines(int adjacentMines) { this.adjacentMines = adjacentMines; }
    public boolean hasMine() { return this.hasMine; }
}
