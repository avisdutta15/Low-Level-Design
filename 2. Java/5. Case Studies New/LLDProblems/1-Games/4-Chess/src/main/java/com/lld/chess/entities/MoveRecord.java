package com.lld.chess.entities;

import com.lld.chess.pieces.Piece;

public class MoveRecord {
    private final int fromRow, fromCol;
    private final int toRow, toCol;
    private final Piece movedPiece;
    private final Piece capturedPiece; // nullable

    public MoveRecord(int fromRow, int fromCol, int toRow, int toCol, Piece movedPiece, Piece capturedPiece) {
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
        this.movedPiece = movedPiece;
        this.capturedPiece = capturedPiece;
    }

    public int getFromRow() { return fromRow; }
    public int getFromCol() { return fromCol; }
    public int getToRow() { return toRow; }
    public int getToCol() { return toCol; }
    public Piece getMovedPiece() { return movedPiece; }
    public Piece getCapturedPiece() { return capturedPiece; }
}
