package com.lld.snakeandladder.entities;

import com.lld.snakeandladder.enums.GameEvent;
import com.lld.snakeandladder.observers.GameObserver;
import com.lld.snakeandladder.strategy.BoardSetupStrategy;
import com.lld.snakeandladder.strategy.DiceStrategy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

public class Game {
    private final Board board;
    private final List<Player> players;
    private int currentPlayerIndex;
    private final DiceStrategy dice;
    private volatile boolean gameOver;
    private Player winner;
    private final List<GameObserver> observers;
    private final Object lock = new Object();

    public Game(int boardSize, BoardSetupStrategy setupStrategy, DiceStrategy dice, List<Player> players) {
        List<BoardEntity> entities = setupStrategy.setup(boardSize);
        this.board = new Board(boardSize, entities);
        this.players = new ArrayList<>(players);
        this.currentPlayerIndex = 0;
        this.dice = dice;
        this.gameOver = false;
        this.winner = null;
        this.observers = new CopyOnWriteArrayList<>();
    }

    /** Play one turn for the current player. Returns true if game is still going. */
    public boolean playTurn() {
        synchronized (lock) {
            if (gameOver) return false;

            // 1. Get the current player and roll the dice
            Player current = players.get(currentPlayerIndex);
            int diceValue = dice.roll();
            notifyObservers(GameEvent.ROLL, current.getName() + " rolled " + diceValue);

            // 2. Calculate the new position and validate it. If invalid then switch turn and return. else update
            int newPos = current.getPosition() + diceValue;

            // no overshoot
            if (newPos > board.getSize()) {
                notifyObservers(GameEvent.MOVE, current.getName() + " stays at " + current.getPosition() + " (overshoot)");
                currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
                return true;
            }
            else{
                current.setPosition(newPos);
                notifyObservers(GameEvent.MOVE, current.getName() + " moved to " + newPos);
            }

            // 3. Resolve chained entities (snake -> ladder -> ...)
            Set<Integer> visited = new HashSet<>();
            while (board.getCell(current.getPosition()).hasEntity() && !visited.contains(current.getPosition())) {
                visited.add(current.getPosition());         // add the current position to the visited set.
                BoardEntity entity = board.getCell(current.getPosition()).getEntity();      // get the entity from the current position
                int from = current.getPosition();           // get the start of entity
                int to = entity.getEnd();                   // get the end of entity
                current.setPosition(to);                    // set the player position to the end of entity

                // notify
                if (entity instanceof Snake) {
                    notifyObservers(GameEvent.SNAKE_BITE, current.getName() + " bitten by snake at " + from + " -> " + entity.getEnd());
                } else if (entity instanceof Ladder) {
                    notifyObservers(GameEvent.LADDER_CLIMB, current.getName() + " climbed ladder at " + from + " -> " + entity.getEnd());
                }
            }

            // 4. check win. Return false if winner found to denote the game ended.
            if (current.getPosition() == board.getSize()) {
                gameOver = true;
                winner = current;
                notifyObservers(GameEvent.WIN, current.getName() + " wins!");
                return false;
            }

            // 5. Goto next player.
            currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
            return true;
        }
    }

    /** Play the entire game until someone wins. */
    public Player playGame() {
        while (playTurn()) { /* keep playing */ }
        return winner;
    }

    // Observer management
    public void subscribe(GameObserver observer) { observers.add(observer); }
    public void unsubscribe(GameObserver observer) { observers.remove(observer); }
    private void notifyObservers(GameEvent event, String message) {
        for (GameObserver observer : observers) observer.onGameEvent(event, message);
    }

    // Getters
    public boolean isGameOver() { return gameOver; }
    public Player getWinner() { return winner; }
    public Board getBoard() { return board; }
}