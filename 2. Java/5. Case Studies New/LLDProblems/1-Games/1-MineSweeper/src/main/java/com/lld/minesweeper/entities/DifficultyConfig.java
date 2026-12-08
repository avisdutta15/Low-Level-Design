package com.lld.minesweeper.entities;

import com.lld.minesweeper.enums.Difficulty;

public class DifficultyConfig {
    private final int rows;
    private final int cols;
    private final int mineCount;

    private DifficultyConfig(int rows, int cols, int mineCount){
        this.rows = rows;
        this.cols = cols;
        this.mineCount = mineCount;
    }

    // Create an object of DifficultyConfig based on the difficulty passed
    public static DifficultyConfig getConfig(Difficulty difficulty){
        return switch (difficulty) {
            case EASY   -> new DifficultyConfig(9, 9, 10);
            case MEDIUM -> new DifficultyConfig(16, 16, 40);
            case HARD   -> new DifficultyConfig(16, 30, 99);
        };
    }

    // Getters and Setters
    public int getRows() { return rows; }
    public int getCols() { return cols; }
    public int getMineCount() { return mineCount; }
}
