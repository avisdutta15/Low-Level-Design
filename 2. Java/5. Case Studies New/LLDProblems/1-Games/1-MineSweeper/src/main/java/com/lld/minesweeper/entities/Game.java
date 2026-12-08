package com.lld.minesweeper.entities;

import com.lld.minesweeper.enums.*;
import com.lld.minesweeper.observer.GameObserver;
import com.lld.minesweeper.strategy.RevealStrategy;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

// Game : orchestrator -- reveal, flag, win/loss, observers
public class Game {
    private final Board board;
    private volatile GameStatus gameStatus;
    private final List<GameObserver> observers;
    private final Object lock = new Object();

    public Game(Difficulty difficulty, RevealStrategy revealStrategy) {
        DifficultyConfig difficultyConfig = DifficultyConfig.getConfig(difficulty);
        this.board = new Board(difficultyConfig, revealStrategy);
        this.gameStatus = GameStatus.NOT_STARTED;
        this.observers = new CopyOnWriteArrayList<>();
    }

    public Game(Difficulty difficulty) {
        this(difficulty, null);
    }

    // A user can take 2 actions : 1. reveal 2. Toggle

    /**
     * Reveals a cell at (row, col).
     * On first click: places mines ensuring safety, transitions to IN_PROGRESS.
     * Returns the list of cells revealed, or empty if the move was invalid.
     */
    public List<Cell> reveal(int row, int col){
        synchronized (lock) {
            // 1. Check the status of the game. Can't act if game is over
            if (this.gameStatus == GameStatus.WON || this.gameStatus == GameStatus.LOST)
                return Collections.emptyList();

            // 2. If the coordinates are not in board bounds
            if (!board.isInBounds(row, col))
                return Collections.emptyList();

            // 3. Flagged cells cannot be revealed until unflagged
            Cell cell = board.getCell(row, col);
            if (cell.getState() == CellState.FLAGGED)
                return Collections.emptyList();

            // 4. First Click? place mines, guaranteeing this cell is safe.
            // After first click, Change the state of the Game : NotStarted->InProgress
            if (gameStatus == GameStatus.NOT_STARTED) {
                board.placeMines(row, col);
                this.gameStatus = GameStatus.IN_PROGRESS;
                notifyObservers(GameEvent.GAME_STARTED);
            }

            List<Cell> revealed = board.revealCell(row, col);
            if(revealed.size()!=0){
                notifyObservers(GameEvent.CELL_REVEALED);
            }

            // State of the cell has been changed after revealing.
            // 5. Check if the cell has mine then declare loss
            if (cell.hasMine()) {
                this.gameStatus = GameStatus.LOST;
                board.revealAllMines();
                notifyObservers(GameEvent.GAME_LOST);
                return revealed;
            }

            // 6. Check win: all non-mine cells revealed
            if (board.areAllNonMinesRevealed()) {
                gameStatus = GameStatus.WON;
                notifyObservers(GameEvent.GAME_WON);
            }
            return revealed;
        }
    }

    /**
     * Toggles flag on cell at (row, col). HIDDEN ↔ FLAGGED.
     * Returns true if toggle succeeded, false otherwise.
     */
    public boolean toggleFlag(int row, int col) {
        synchronized (lock) {
            if (gameStatus == GameStatus.WON || gameStatus == GameStatus.LOST)
                return false;

            if (!board.isInBounds(row, col))
                return false;

            boolean toggled = board.getCell(row, col).toggleFlag();
            if(toggled)
                notifyObservers(GameEvent.CELL_FLAGGED);

            return toggled;
        }
    }

    // observer management
    public void subscribe(GameObserver observer){
        observers.add(observer);
    }
    public void unsubscribe(GameObserver observer){
        observers.remove(observer);
    }
    private void notifyObservers(GameEvent gameEvent){
        for(GameObserver observer : observers){
            observer.notify(gameEvent);
        }
    }

    // getters and setters
    public GameStatus getGameStatus(){ return  this.gameStatus; }
    public Board getBoard() { return this.board; }
}
