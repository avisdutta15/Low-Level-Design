package com.lld.snakeandladder.strategy;

import com.lld.snakeandladder.entities.BoardEntity;
import com.lld.snakeandladder.entities.Ladder;
import com.lld.snakeandladder.entities.Snake;

import java.util.List;

public class MediumSetup implements BoardSetupStrategy {
    @Override
    public List<BoardEntity> setup(int boardSize) {
        // balanced snakes and ladders
        return List.of(
                new Snake(17, 7), new Snake(54, 34), new Snake(62, 19),
                new Snake(87, 24), new Snake(95, 75),
                new Ladder(3, 22), new Ladder(8, 30), new Ladder(28, 76),
                new Ladder(58, 77), new Ladder(75, 86)
        );
    }
}
