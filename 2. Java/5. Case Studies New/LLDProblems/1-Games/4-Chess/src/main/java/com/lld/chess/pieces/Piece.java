package com.lld.chess.pieces;

import com.lld.chess.entities.Board;
import com.lld.chess.enums.Color;
import com.lld.chess.enums.PieceType;

import java.util.ArrayList;
import java.util.List;

public abstract class Piece {
    protected final Color color;
    protected final PieceType type;

    public Piece(Color color, PieceType type) {
        this.color = color;
        this.type = type;
    }

    // each subclass defines its own movement rules
    public abstract List<int[]> getValidMoves(Board board, int row, int col);

    // helper for sliding pieces (Queen, Rook, Bishop)
    protected List<int[]> slideMoves(Board board, int row, int col, int[][] directions) {
        List<int[]> moves = new ArrayList<>();
        for (int[] dir : directions) {
            int r = row + dir[0], c = col + dir[1];
            while (board.isInBounds(r, c)) {
                if (board.getCell(r, c).isEmpty()) {
                    moves.add(new int[]{r, c});
                } else {
                    // can capture enemy, but stop sliding
                    if (board.getCell(r, c).getPiece().getColor() != this.color) {
                        moves.add(new int[]{r, c});
                    }
                    break; // blocked by any piece
                }
                r += dir[0];
                c += dir[1];
            }
        }
        return moves;
    }

    public Color getColor() { return color; }
    public PieceType getType() { return type; }
}
