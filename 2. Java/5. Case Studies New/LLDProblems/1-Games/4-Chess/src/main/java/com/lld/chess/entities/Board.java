package com.lld.chess.entities;

import com.lld.chess.enums.Color;
import com.lld.chess.enums.PieceType;
import com.lld.chess.pieces.*;

import java.util.ArrayList;
import java.util.List;

public class Board {
    private final Cell[][] grid;
    public static final int SIZE = 8;

    public Board() {
        grid = new Cell[SIZE][SIZE];
        for (int r = 0; r < SIZE; r++)
            for (int c = 0; c < SIZE; c++)
                grid[r][c] = new Cell(r, c);
        initializeBoard();
    }

    private void initializeBoard() {
        // Black pieces: row 0 = back rank, row 1 = pawns
        placeBackRank(0, Color.BLACK);
        for (int c = 0; c < SIZE; c++) grid[1][c].setPiece(new Pawn(Color.BLACK));

        // White pieces: row 7 = back rank, row 6 = pawns
        placeBackRank(7, Color.WHITE);
        for (int c = 0; c < SIZE; c++) grid[6][c].setPiece(new Pawn(Color.WHITE));
    }

    private void placeBackRank(int row, Color color) {
        grid[row][0].setPiece(new Rook(color));
        grid[row][1].setPiece(new Knight(color));
        grid[row][2].setPiece(new Bishop(color));
        grid[row][3].setPiece(new Queen(color));
        grid[row][4].setPiece(new King(color));
        grid[row][5].setPiece(new Bishop(color));
        grid[row][6].setPiece(new Knight(color));
        grid[row][7].setPiece(new Rook(color));
    }

    public Cell getCell(int row, int col) { return grid[row][col]; }
    public boolean isInBounds(int row, int col) { return row >= 0 && row < SIZE && col >= 0 && col < SIZE; }

    /** Find the king of given color. Returns [row, col]. */
    public int[] findKing(Color color) {
        for (int r = 0; r < SIZE; r++)
            for (int c = 0; c < SIZE; c++)
                if (!grid[r][c].isEmpty() && grid[r][c].getPiece().getType() == PieceType.KING
                        && grid[r][c].getPiece().getColor() == color)
                    return new int[]{r, c};
        throw new RuntimeException("King not found for " + color);
    }

    /** Check if any piece of attackerColor can reach (row, col). */
    public boolean isSquareAttacked(int row, int col, Color attackerColor) {
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (grid[r][c].isEmpty()) continue;
                Piece p = grid[r][c].getPiece();
                if (p.getColor() != attackerColor) continue;
                for (int[] move : p.getValidMoves(this, r, c)) {
                    if (move[0] == row && move[1] == col) return true;
                }
            }
        }
        return false;
    }

    /** Get all pieces of a color with their positions. */
    public List<int[]> getAllPiecePositions(Color color) {
        List<int[]> positions = new ArrayList<>();
        for (int r = 0; r < SIZE; r++)
            for (int c = 0; c < SIZE; c++)
                if (!grid[r][c].isEmpty() && grid[r][c].getPiece().getColor() == color)
                    positions.add(new int[]{r, c});
        return positions;
    }
}
