package com.lld.chess.entities;

import com.lld.chess.enums.Color;

public class Player {
    private final String id;
    private final String name;
    private Color color;
    private int rank;

    public Player(String id, String name, int rank) {
        this.id = id;
        this.name = name;
        this.rank = rank;
    }

    public Player(String id, String name) {
        this(id, name, 1200);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }
    public int getRank() { return rank; }
    public void setRank(int rank) { this.rank = rank; }

    @Override
    public String toString() {
        return name + " (rank=" + rank + ")";
    }
}
