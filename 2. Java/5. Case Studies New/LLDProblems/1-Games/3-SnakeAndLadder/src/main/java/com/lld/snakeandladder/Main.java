package com.lld.snakeandladder;

import com.lld.snakeandladder.entities.*;
import com.lld.snakeandladder.observers.*;
import com.lld.snakeandladder.strategy.*;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        System.out.println("=== EASY GAME (2 players) ===");
        Game easyGame = new Game(100, new EasySetup(), new StandardDice(),
                List.of(new Player("Alice"), new Player("Bob")));
        easyGame.subscribe(new ConsoleObserver());
        Player winner1 = easyGame.playGame();
        System.out.println("Winner: " + winner1.getName());

        System.out.println("\n=== HARD GAME (3 players) ===");
        Game hardGame = new Game(100, new HardSetup(), new StandardDice(),
                List.of(new Player("Charlie"), new Player("Diana"), new Player("Eve")));
        hardGame.subscribe(new ConsoleObserver());
        Player winner2 = hardGame.playGame();
        System.out.println("Winner: " + winner2.getName());

        System.out.println("\n=== SMALL BOARD (size 20, medium difficulty) ===");
        // custom setup for small board
        Game smallGame = new Game(20, board -> List.of(
                new Snake(18, 5), new Snake(15, 8),
                new Ladder(3, 12), new Ladder(7, 16)
        ), new StandardDice(), List.of(new Player("Frank"), new Player("Grace")));
        smallGame.subscribe(new ConsoleObserver());
        Player winner3 = smallGame.playGame();
        System.out.println("Winner: " + winner3.getName());

        /*
                BoardSetupStrategy is an interface with one method: List<BoardEntity> setup(int boardSize).
                Since it's a single-method interface (functional interface), you can replace a full class with a lambda:

                // This lambda:
                board -> List.of(new Snake(18, 5), new Ladder(3, 12))

                // Is equivalent to this class:
                class CustomSetup implements BoardSetupStrategy {
                        @Override
                        public List<BoardEntity> setup(int boardSize) {
                                return List.of(new Snake(18, 5), new Ladder(3, 12));
                        }
                }
         */
    }
}

