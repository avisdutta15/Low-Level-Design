package com.lld.chess.pieces;

import com.lld.chess.entities.Board;
import com.lld.chess.enums.Color;
import com.lld.chess.enums.PieceType;

import java.util.ArrayList;
import java.util.List;

public class King extends Piece {
    private static final int[][] DIRS = {
            {-1,-1},{-1,0},{-1,1},{0,-1},{0,1},{1,-1},{1,0},{1,1}
    };

    public King(Color color) { super(color, PieceType.KING); }

    @Override
    public List<int[]> getValidMoves(Board board, int row, int col) {
        List<int[]> moves = new ArrayList<>();
        for (int[] d : DIRS) {
            int r = row + d[0], c = col + d[1];
            if (board.isInBounds(r, c) &&
                    (board.getCell(r, c).isEmpty() || board.getCell(r, c).getPiece().getColor() != color)) {
                moves.add(new int[]{r, c});
            }
        }
        return moves;
    }
}
