package com.lld.minesweeper.strategy;

import com.lld.minesweeper.entities.Board;
import com.lld.minesweeper.entities.Cell;

import java.util.List;

public interface RevealStrategy {
    List<Cell> revealCell(Board board, int row, int col);
}
