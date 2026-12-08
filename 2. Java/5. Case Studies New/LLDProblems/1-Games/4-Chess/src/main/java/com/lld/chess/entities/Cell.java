package com.lld.chess.entities;

import com.lld.chess.pieces.Piece;

public class Cell {
    private final int row;
    private final int col;
    private Piece piece;

    public Cell(int row, int col) {
        this.row = row;
        this.col = col;
        this.piece = null;
    }

    public boolean isEmpty() { return piece == null; }
    public Piece getPiece() { return piece; }
    public void setPiece(Piece piece) { this.piece = piece; }
    public void clearPiece() { this.piece = null; }
    public int getRow() { return row; }
    public int getCol() { return col; }
}
