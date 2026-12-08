package com.lld.snakeandladder.entities;

import java.util.List;

public class Board {
    private final Cell[] cells; // 1-indexed, cells[0] unused
    private final int size;

    public Board(int size, List<BoardEntity> entities) {
        this.size = size;
        this.cells = new Cell[size + 1];        // cells is a 1D array
        for (int i = 0; i <= size; i++)
            cells[i] = new Cell(i);

        // place entities on the board
        for (BoardEntity entity : entities) {
            cells[entity.getStart()].setEntity(entity);
        }
    }

    public Cell getCell(int position) { return cells[position]; }
    public int getSize() { return size; }
    public boolean isValidPosition(int pos) { return pos >= 1 && pos <= size; }
}
