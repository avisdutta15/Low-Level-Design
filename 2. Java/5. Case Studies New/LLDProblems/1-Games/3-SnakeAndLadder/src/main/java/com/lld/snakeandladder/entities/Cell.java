package com.lld.snakeandladder.entities;

public class Cell {
    private final int position;
    private BoardEntity entity; // nullable

    public Cell(int position) {
        this.position = position;
        this.entity = null;
    }

    public int getPosition() { return position; }
    public BoardEntity getEntity() { return entity; }
    public void setEntity(BoardEntity entity) { this.entity = entity; }
    public boolean hasEntity() { return entity != null; }
}
