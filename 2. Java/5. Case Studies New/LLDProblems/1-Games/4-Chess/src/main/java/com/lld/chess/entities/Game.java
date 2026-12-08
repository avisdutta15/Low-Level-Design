package com.lld.chess.entities;

import com.lld.chess.enums.*;
import com.lld.chess.observer.GameObserver;
import com.lld.chess.pieces.Piece;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class Game {
    private final Board board;
    private final Player[] players; // [0]=WHITE, [1]=BLACK
    private int currentPlayerIndex;
    private final Stack<MoveRecord> moveHistory;
    private volatile GameStatus status;
    private final List<GameObserver> observers;
    private final Object lock = new Object();

    public Game(Player white, Player black) {
        this.board = new Board();
        white.setColor(Color.WHITE);
        black.setColor(Color.BLACK);
        this.players = new Player[]{white, black};
        this.currentPlayerIndex = 0; // white goes first
        this.moveHistory = new Stack<>();
        this.status = GameStatus.IN_PROGRESS;
        this.observers = new CopyOnWriteArrayList<>();
    }

    public boolean makeMove(int fromRow, int fromCol, int toRow, int toCol) {
        synchronized (lock) {
            if (status != GameStatus.IN_PROGRESS) return false;
            if (!board.isInBounds(fromRow, fromCol) || !board.isInBounds(toRow, toCol)) return false;

            // piece must exist and belong to current player
            Cell fromCell = board.getCell(fromRow, fromCol);
            if (fromCell.isEmpty()) return false;
            Piece piece = fromCell.getPiece();
            Color currentColor = players[currentPlayerIndex].getColor();
            if (piece.getColor() != currentColor) return false;

            // target must be in piece's valid moves
            List<int[]> validMoves = piece.getValidMoves(board, fromRow, fromCol);
            boolean targetValid = false;
            for (int[] m : validMoves) {
                if (m[0] == toRow && m[1] == toCol) { targetValid = true; break; }
            }
            if (!targetValid) return false;

            // simulate the move
            Cell toCell = board.getCell(toRow, toCol);
            Piece captured = toCell.getPiece();
            toCell.setPiece(piece);
            fromCell.clearPiece();

            // can't move into check -- if own king is in check after move, undo
            if (isInCheck(currentColor)) {
                fromCell.setPiece(piece);
                toCell.setPiece(captured);
                return false;
            }

            // move is legal -- record it
            moveHistory.push(new MoveRecord(fromRow, fromCol, toRow, toCol, piece, captured));

            Color opponentColor = currentColor.opposite();
            String moveDesc = piece.getType() + " " + toCoord(fromRow, fromCol) + " -> " + toCoord(toRow, toCol);

            // check opponent state
            if (isInCheck(opponentColor)) {
                if (!hasLegalMoves(opponentColor)) {
                    status = (currentColor == Color.WHITE) ? GameStatus.WHITE_WON : GameStatus.BLACK_WON;
                    notifyObservers(GameEvent.CHECKMATE, "Checkmate! " + players[currentPlayerIndex].getName() + " wins. " + moveDesc);
                    return true;
                }
                notifyObservers(GameEvent.CHECK, "Check! " + moveDesc);
            } else if (!hasLegalMoves(opponentColor)) {
                status = GameStatus.STALEMATE;
                notifyObservers(GameEvent.STALEMATE, "Stalemate! " + moveDesc);
                return true;
            }

            notifyObservers(GameEvent.MOVE_MADE, players[currentPlayerIndex].getName() + ": " + moveDesc);
            currentPlayerIndex = 1 - currentPlayerIndex;
            return true;
        }
    }

    public boolean undo() {
        synchronized (lock) {
            if (moveHistory.isEmpty()) return false;

            MoveRecord last = moveHistory.pop();
            board.getCell(last.getFromRow(), last.getFromCol()).setPiece(last.getMovedPiece());
            board.getCell(last.getToRow(), last.getToCol()).setPiece(last.getCapturedPiece()); // null if no capture

            if (status != GameStatus.IN_PROGRESS) {
                status = GameStatus.IN_PROGRESS;
            }

            // switch turn back
            currentPlayerIndex = (last.getMovedPiece().getColor() == Color.WHITE) ? 0 : 1;
            notifyObservers(GameEvent.MOVE_UNDONE, "Undid " + last.getMovedPiece().getType()
                    + " " + toCoord(last.getFromRow(), last.getFromCol()) + " -> " + toCoord(last.getToRow(), last.getToCol()));
            return true;
        }
    }

    public boolean isInCheck(Color color) {
        int[] kingPos = board.findKing(color);
        return board.isSquareAttacked(kingPos[0], kingPos[1], color.opposite());
    }

    /** Can this color make any legal move? (for checkmate/stalemate detection) */
    private boolean hasLegalMoves(Color color) {
        for (int[] pos : board.getAllPiecePositions(color)) {
            Piece p = board.getCell(pos[0], pos[1]).getPiece();
            for (int[] move : p.getValidMoves(board, pos[0], pos[1])) {
                // simulate
                Cell from = board.getCell(pos[0], pos[1]);
                Cell to = board.getCell(move[0], move[1]);
                Piece captured = to.getPiece();
                to.setPiece(p);
                from.clearPiece();

                boolean stillInCheck = isInCheck(color);

                // undo simulation
                from.setPiece(p);
                to.setPiece(captured);

                if (!stillInCheck) return true; // at least one legal move exists
            }
        }
        return false;
    }

    private String toCoord(int row, int col) {
        return "" + (char)('a' + col) + (8 - row); // e.g. (6,4) -> "e2"
    }

    // Observer management
    public void subscribe(GameObserver observer) { observers.add(observer); }
    public void unsubscribe(GameObserver observer) { observers.remove(observer); }
    private void notifyObservers(GameEvent event, String message) {
        for (GameObserver observer : observers) observer.onGameEvent(event, message);
    }

    // Getters
    public Board getBoard() { return board; }
    public GameStatus getStatus() { return status; }
    public Player getCurrentPlayer() { return players[currentPlayerIndex]; }
    public Player[] getPlayers() { return players; }
}
