package com.lld.chess.pieces;

import com.lld.chess.entities.Board;
import com.lld.chess.enums.Color;
import com.lld.chess.enums.PieceType;

import java.util.ArrayList;
import java.util.List;

public class Pawn extends Piece {

    public Pawn(Color color) { super(color, PieceType.PAWN); }

    @Override
    public List<int[]> getValidMoves(Board board, int row, int col) {
        List<int[]> moves = new ArrayList<>();
        int dir = (color == Color.WHITE) ? -1 : 1;   // white moves up (row decreases), black moves down
        int startRow = (color == Color.WHITE) ? 6 : 1;

        // 1 step forward
        int r = row + dir;
        if (board.isInBounds(r, col) && board.getCell(r, col).isEmpty()) {
            moves.add(new int[]{r, col});

            // 2 steps forward from start row
            int r2 = row + 2 * dir;
            if (row == startRow && board.isInBounds(r2, col) && board.getCell(r2, col).isEmpty()) {
                moves.add(new int[]{r2, col});
            }
        }

        // diagonal captures
        for (int dc : new int[]{-1, 1}) {
            int c = col + dc;
            if (board.isInBounds(r, c) && !board.getCell(r, c).isEmpty()
                    && board.getCell(r, c).getPiece().getColor() != color) {
                moves.add(new int[]{r, c});
            }
        }

        return moves;
    }
}
