package com.lld.minesweeper.strategy;

import com.lld.minesweeper.entities.Board;
import com.lld.minesweeper.entities.Cell;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class CascadeRevealStrategy implements RevealStrategy{
    private static final int[][] dirs = {
            {-1, -1}, {-1, 0}, {-1, 1},
            {0, -1},           {0, 1},
            {1, -1},  {1, 0},  {1, 1}
    };

    @Override
    public List<Cell> revealCell(Board board, int row, int col) {
        Cell cell = board.getCell(row, col);
        List<Cell> revealed = new ArrayList<>();

        // I can reveal this cell only if:
        // 1. It is not flagged / revealed already.  If it was already revealed/flagged, return empty.
        if(cell.reveal() == false)
            return revealed;

        revealed.add(cell);

        // 2. If this cell it not a mine and has 0 adjacentMineCount
        if(cell.hasMine() == false && cell.getAdjacentMines() == 0){
            Queue<int[]> queue = new LinkedList<>();
            queue.add(new int[]{row, col});

            while (!queue.isEmpty()) {
                int[] current = queue.poll();
                for (int[] dir : dirs) {
                    int nr = current[0] + dir[0];
                    int nc = current[1] + dir[1];

                    if (!board.isInBounds(nr, nc)) continue;

                    Cell neighbor = board.getCell(nr, nc);
                    if (!neighbor.reveal()) continue; // already revealed or flagged

                    revealed.add(neighbor);
                    // Only expand zeros -- boundary cells (adjacentMines > 0) are revealed but not expanded
                    if (neighbor.getAdjacentMines() == 0) {
                        queue.add(new int[]{nr, nc});
                    }
                }
            }
        }
        return revealed;
    }
}
