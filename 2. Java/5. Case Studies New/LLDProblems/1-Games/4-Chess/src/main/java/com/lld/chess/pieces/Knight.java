package com.lld.chess.pieces;

import com.lld.chess.entities.Board;
import com.lld.chess.enums.Color;
import com.lld.chess.enums.PieceType;

import java.util.ArrayList;
import java.util.List;

public class Knight extends Piece {
    private static final int[][] JUMPS = {
            {-2,-1},{-2,1},{-1,-2},{-1,2},{1,-2},{1,2},{2,-1},{2,1}
    };

    public Knight(Color color) { super(color, PieceType.KNIGHT); }

    @Override
    public List<int[]> getValidMoves(Board board, int row, int col) {
        List<int[]> moves = new ArrayList<>();
        for (int[] j : JUMPS) {
            int r = row + j[0], c = col + j[1];
            if (board.isInBounds(r, c) &&
                    (board.getCell(r, c).isEmpty() || board.getCell(r, c).getPiece().getColor() != color)) {
                moves.add(new int[]{r, c});
            }
        }
        return moves;
    }
}
