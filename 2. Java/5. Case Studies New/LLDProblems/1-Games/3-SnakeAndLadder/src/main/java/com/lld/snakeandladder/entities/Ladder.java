package com.lld.snakeandladder.entities;

public class Ladder extends BoardEntity {
    public Ladder(int bottom, int top) {
        super(bottom, top);
        if (top <= bottom) throw new IllegalArgumentException("Ladder top must be above bottom");
    }
}
