package com.lld.snakeandladder.strategy;

import com.lld.snakeandladder.entities.BoardEntity;
import com.lld.snakeandladder.entities.Ladder;
import com.lld.snakeandladder.entities.Snake;

import java.util.List;

public class EasySetup implements BoardSetupStrategy {
    @Override
    public List<BoardEntity> setup(int boardSize) {
        // few short snakes, many long ladders
        return List.of(
                new Snake(25, 5), new Snake(47, 15), new Snake(65, 52),
                new Ladder(3, 38), new Ladder(12, 50), new Ladder(28, 64),
                new Ladder(51, 87), new Ladder(71, 92), new Ladder(80, 99)
        );
    }
}
