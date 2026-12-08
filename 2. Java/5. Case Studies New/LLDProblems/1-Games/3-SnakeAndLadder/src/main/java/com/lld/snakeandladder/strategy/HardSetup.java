package com.lld.snakeandladder.strategy;

import com.lld.snakeandladder.entities.BoardEntity;
import com.lld.snakeandladder.entities.Ladder;
import com.lld.snakeandladder.entities.Snake;

import java.util.List;

public class HardSetup implements BoardSetupStrategy {
    @Override
    public List<BoardEntity> setup(int boardSize) {
        // many long snakes, few short ladders
        return List.of(
                new Snake(17, 2), new Snake(35, 5), new Snake(49, 11),
                new Snake(62, 19), new Snake(78, 30), new Snake(87, 24),
                new Snake(95, 56), new Snake(99, 41),
                new Ladder(6, 14), new Ladder(23, 31), new Ladder(60, 67)
        );
    }
}