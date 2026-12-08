package com.lld.chess.pieces;

import com.lld.chess.entities.Board;
import com.lld.chess.enums.Color;
import com.lld.chess.enums.PieceType;

import java.util.List;

public class Bishop extends Piece {
    private static final int[][] DIRS = {{-1,-1},{-1,1},{1,-1},{1,1}};

    public Bishop(Color color) { super(color, PieceType.BISHOP); }

    @Override
    public List<int[]> getValidMoves(Board board, int row, int col) {
        return slideMoves(board, row, col, DIRS);
    }
}
