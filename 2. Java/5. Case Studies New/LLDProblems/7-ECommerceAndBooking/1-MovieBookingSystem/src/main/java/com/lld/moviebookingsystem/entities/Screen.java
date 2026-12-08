package com.lld.moviebookingsystem.entities;

public class Screen {
    private final String id;
    private final String name;
    private final int rows;
    private final int seatsPerRow;

    public Screen(String id, String name, int rows, int seatsPerRow) {
        this.id = id;
        this.name = name;
        this.rows = rows;
        this.seatsPerRow = seatsPerRow;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getRows() { return rows; }
    public int getSeatsPerRow() { return seatsPerRow; }
}
