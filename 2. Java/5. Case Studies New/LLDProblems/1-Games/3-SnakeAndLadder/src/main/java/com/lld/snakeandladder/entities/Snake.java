package com.lld.snakeandladder.entities;

public class Snake extends BoardEntity {
    public Snake(int head, int tail) {
        super(head, tail);
        if (tail >= head) throw new IllegalArgumentException("Snake tail must be below head");
    }
}
