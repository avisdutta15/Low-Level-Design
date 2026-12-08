package com.lld.snakeandladder.entities;

public class Player {
    private final String name;
    private int position; // 0 = off-board (hasn't started)

    public Player(String name) {
        this.name = name;
        this.position = 0;
    }

    public String getName() { return name; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
}
