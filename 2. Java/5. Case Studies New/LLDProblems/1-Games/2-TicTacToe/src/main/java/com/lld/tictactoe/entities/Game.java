package com.lld.tictactoe.entities;

import com.lld.tictactoe.enums.GameEvent;
import com.lld.tictactoe.enums.GameStatus;
import com.lld.tictactoe.enums.Symbol;
import com.lld.tictactoe.observer.GameObserver;

import java.util.List;
import java.util.Stack;
import java.util.concurrent.CopyOnWriteArrayList;

public class Game {
    private final Board board;
    private final Player[] players;
    private int currentPlayerIndex;
    private final Stack<Move> moveHistory;
    private final WinTracker winTracker;
    private volatile GameStatus status;
    private final List<GameObserver> observers;
    private final Object lock = new Object();

    public Game(Player playerX, Player playerO, int boardSize) {
        this.board = new Board(boardSize);
        this.players = new Player[]{playerX, playerO};
        this.currentPlayerIndex = 0; // X goes first
        this.moveHistory = new Stack<>();
        this.winTracker = new WinTracker(boardSize);
        this.status = GameStatus.IN_PROGRESS;
        this.observers = new CopyOnWriteArrayList<>();
    }

    public Game(Player playerX, Player playerO) {
        this(playerX, playerO, 3);
    }

    // ============================================================
    // V1: Simple -- board scan win check, no undo
    // Present this first in an interview. Easy to write and explain.
    // Win check is O(n) via board.checkWin() which scans row/col/diags.
    // Observer notifications included in all versions.
    // ============================================================
    public boolean makeMove(int row, int col) {
        synchronized (lock) {
            if (status != GameStatus.IN_PROGRESS) return false;
            if (!board.isInBounds(row, col)) return false;

            Player current = players[currentPlayerIndex];
            if (!board.placeSymbol(row, col, current.getSymbol())) return false;

            // O(n) win check -- scans row, col, diagonals of the last move
            Symbol winner = board.checkWin(row, col);
            if (winner != Symbol.EMPTY) {
                status = (winner == Symbol.X) ? GameStatus.X_WON : GameStatus.O_WON;
                notifyObservers(GameEvent.GAME_WON, current.getName() + " (" + winner + ") wins!");
                return true;
            }
            if (board.isFull()) {
                status = GameStatus.DRAW;
                notifyObservers(GameEvent.GAME_DRAW, "It's a draw!");
                return true;
            }

            notifyObservers(GameEvent.MOVE_MADE, current.getName() + " placed " + current.getSymbol() + " at (" + row + "," + col + ")");
            currentPlayerIndex = 1 - currentPlayerIndex;
            return true;
        }
    }

    // ============================================================
    // V2: + Undo support (move history stack -- Command Pattern)
    // Follow-up: "How would you add undo?"
    // Push each move onto a Stack. Undo pops and clears the cell.
    // Still uses O(n) board.checkWin().
    // ============================================================
    public boolean makeMoveV2(int row, int col) {
        synchronized (lock) {
            if (status != GameStatus.IN_PROGRESS) return false;
            if (!board.isInBounds(row, col)) return false;

            Player current = players[currentPlayerIndex];
            if (!board.placeSymbol(row, col, current.getSymbol())) return false;

            moveHistory.push(new Move(row, col, current.getSymbol())); // <-- undo support

            Symbol winner = board.checkWin(row, col);
            if (winner != Symbol.EMPTY) {
                status = (winner == Symbol.X) ? GameStatus.X_WON : GameStatus.O_WON;
                notifyObservers(GameEvent.GAME_WON, current.getName() + " (" + winner + ") wins!");
                return true;
            }
            if (board.isFull()) {
                status = GameStatus.DRAW;
                notifyObservers(GameEvent.GAME_DRAW, "It's a draw!");
                return true;
            }

            notifyObservers(GameEvent.MOVE_MADE, current.getName() + " placed " + current.getSymbol() + " at (" + row + "," + col + ")");
            currentPlayerIndex = 1 - currentPlayerIndex;
            return true;
        }
    }

    // ============================================================
    // V3: + O(1) WinTracker
    // Follow-up: "Can you make win detection O(1)?"
    // WinTracker uses +1/-1 counters per row/col/diagonal.
    // Replaces board.checkWin() with winTracker.checkWin().
    // ============================================================
    public boolean makeMoveV3(int row, int col) {
        synchronized (lock) {
            if (status != GameStatus.IN_PROGRESS) return false;
            if (!board.isInBounds(row, col)) return false;

            Player current = players[currentPlayerIndex];
            if (!board.placeSymbol(row, col, current.getSymbol())) return false;

            winTracker.recordMove(row, col, current.getSymbol()); // <-- O(1) tracking
            moveHistory.push(new Move(row, col, current.getSymbol()));

            // O(1) win check via counters
            Symbol winner = winTracker.checkWin(row, col);
            if (winner != Symbol.EMPTY) {
                status = (winner == Symbol.X) ? GameStatus.X_WON : GameStatus.O_WON;
                notifyObservers(GameEvent.GAME_WON, current.getName() + " (" + winner + ") wins!");
                return true;
            }
            if (board.isFull()) {
                status = GameStatus.DRAW;
                notifyObservers(GameEvent.GAME_DRAW, "It's a draw!");
                return true;
            }

            notifyObservers(GameEvent.MOVE_MADE, current.getName() + " placed " + current.getSymbol() + " at (" + row + "," + col + ")");
            currentPlayerIndex = 1 - currentPlayerIndex;
            return true;
        }
    }

    // ============================================================
    // Undo -- works with V2 and V3
    // ============================================================
    public boolean undo() {
        synchronized (lock) {
            if (moveHistory.isEmpty()) return false;

            Move last = moveHistory.pop();
            board.clearCell(last.getRow(), last.getCol());
            winTracker.undoMove(last.getRow(), last.getCol(), last.getSymbol());

            // If game was over, resume it
            if (status != GameStatus.IN_PROGRESS) {
                status = GameStatus.IN_PROGRESS;
            }

            // Switch turn back to the player who made the undone move
            currentPlayerIndex = (last.getSymbol() == Symbol.X) ? 0 : 1;

            notifyObservers(GameEvent.MOVE_UNDONE, "Undid " + last.getSymbol() + " at (" + last.getRow() + "," + last.getCol() + ")");
            return true;
        }
    }

    // Observer management
    public void subscribe(GameObserver observer) { observers.add(observer); }
    public void unsubscribe(GameObserver observer) { observers.remove(observer); }

    private void notifyObservers(GameEvent event, String message) {
        for (GameObserver observer : observers) {
            observer.onGameEvent(event, message);
        }
    }

    // Getters
    public Board getBoard() { return board; }
    public GameStatus getStatus() { return status; }
    public Player getCurrentPlayer() { return players[currentPlayerIndex]; }
}

