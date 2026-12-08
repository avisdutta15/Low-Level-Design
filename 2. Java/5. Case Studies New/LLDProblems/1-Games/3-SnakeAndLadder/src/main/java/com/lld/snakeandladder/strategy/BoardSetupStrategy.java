package com.lld.snakeandladder.strategy;

import com.lld.snakeandladder.entities.BoardEntity;

import java.util.List;

public interface BoardSetupStrategy {
    List<BoardEntity> setup(int boardSize);
}
