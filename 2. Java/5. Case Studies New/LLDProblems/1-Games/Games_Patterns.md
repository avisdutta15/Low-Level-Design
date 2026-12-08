# Games -- Interview Revision Notes

Quick-reference patterns, approaches, and concurrency techniques extracted from:
MineSweeper, TicTacToe, SnakeAndLadder, Chess.

---

## Table of Contents

- [1. The Game Orchestrator -- Every Game's Skeleton](#1-the-game-orchestrator----every-games-skeleton)
- [2. Board Representation](#2-board-representation)
- [3. Move Validation -- Escalating Complexity](#3-move-validation----escalating-complexity)
- [4. Win/Draw Detection](#4-windraw-detection)
- [5. Command Pattern -- Undo via Move Stack](#5-command-pattern----undo-via-move-stack)
- [6. Strategy Pattern -- Pluggable Algorithms](#6-strategy-pattern----pluggable-algorithms)
- [7. Template Method -- Polymorphic Pieces](#7-template-method----polymorphic-pieces)
- [8. Observer Pattern -- Game Events](#8-observer-pattern----game-events)
- [9. Inheritance vs Composition for Game Entities](#9-inheritance-vs-composition-for-game-entities)
- [10. Concurrency -- The Standard Game Toolkit](#10-concurrency----the-standard-game-toolkit)
- [11. Cross-Problem Pattern Matrix](#11-cross-problem-pattern-matrix)
- [12. Interview Approach (5-minute plan)](#12-interview-approach-5-minute-plan)

---

## 1. The Game Orchestrator -- Every Game's Skeleton

```java
public class Game {
    private final Board board;
    private final Player[] players;
    private int currentPlayerIndex;
    private volatile GameStatus status = GameStatus.IN_PROGRESS;
    private final List<GameObserver> observers = new CopyOnWriteArrayList<>();
    private final Object lock = new Object();

    public boolean makeMove(...) {
        synchronized (lock) {
            // 1. Validate: game not over, in bounds, legal move
            // 2. Apply move to board
            // 3. Check win/draw/loss
            // 4. Switch turn (if applicable)
            // 5. Notify observers
        }
    }
}
```

**Turn management:**
- 2-player: `currentPlayerIndex = 1 - currentPlayerIndex`
- N-player: `currentPlayerIndex = (currentPlayerIndex + 1) % players.size()`
- Single-player (MineSweeper): no turn tracking, just action → check outcome

---

## 2. Board Representation

```
TicTacToe:       Symbol[][] grid      (enum values in 2D array, simplest)
MineSweeper:     Cell[][] grid        (Cell objects with state machine)
SnakeAndLadder:  Cell[] cells         (1D array, 1-indexed, linear positions)
Chess:           Cell[8][8] grid      (Cell holds optional Piece reference)
```

**Rule of thumb:** Simple games use enum/primitive arrays. Complex games use Cell objects. All use direct array indexing, no Map-based boards.

---

## 3. Move Validation -- Escalating Complexity

### Level 1: Occupancy check (TicTacToe)

```java
if (board.getSymbol(row, col) != Symbol.EMPTY) return false;
```

### Level 2: State-based (MineSweeper)

```java
if (cell.getState() != CellState.HIDDEN) return false;  // can't reveal flagged/revealed
```

### Level 3: Overshoot rule (SnakeAndLadder)

```java
int newPos = player.getPosition() + diceValue;
if (newPos > boardSize) return; // stay, no overshoot
```

### Level 4: Simulate-and-verify (Chess)

```java
// 1. Piece belongs to current player?
// 2. Target in piece.getValidMoves(board)?
// 3. Simulate the move on the board
// 4. Is own king in check after the move? If yes → undo, illegal
boolean isLegal = !isInCheck(currentColor); // after simulation
```

Three-layer validation: ownership → valid moves list → post-move check safety.

---

## 4. Win/Draw Detection

### O(1) WinTracker (TicTacToe)

```java
public class WinTracker {
    private int[] rowCounts, colCounts;
    private int diagCount, antiDiagCount;

    public void recordMove(int row, int col, Symbol symbol) {
        int delta = (symbol == Symbol.X) ? 1 : -1;
        rowCounts[row] += delta;
        colCounts[col] += delta;
        if (row == col) diagCount += delta;                 // main diagonal
        if (row + col == boardSize - 1) antiDiagCount += delta;  // anti diagonal
    }

    public Symbol checkWin(int row, int col) {
        if (Math.abs(rowCounts[row]) == boardSize) return rowCounts[row] > 0 ? X : O;
        if (Math.abs(colCounts[col]) == boardSize) return colCounts[col] > 0 ? X : O;
        // ... same for diagonals
        return Symbol.EMPTY;
    }

    public void undoMove(int row, int col, Symbol symbol) {
        int delta = (symbol == Symbol.X) ? -1 : 1;  // reverse
        // ... reverse all counters
    }
}
```

X adds +1, O adds −1. Win when any counter reaches ±boardSize. Only check counters affected by last move. **O(1) per move.**

### Check / Checkmate / Stalemate (Chess)

```java
boolean isInCheck(Color color) {
    int[] king = board.findKing(color);
    return board.isSquareAttacked(king[0], king[1], opponentColor);
}

boolean hasLegalMoves(Color color) {
    // Brute-force: for each piece, for each valid move,
    // simulate and check if own king is still safe
    for (each piece of color) {
        for (each validMove of piece) {
            simulate move → still in check? → if no, return true
        }
    }
    return false;
}

// After a move:
if (isInCheck(opponent) && !hasLegalMoves(opponent)) → CHECKMATE
if (!isInCheck(opponent) && !hasLegalMoves(opponent)) → STALEMATE
```

### Other games

```
MineSweeper:    Win = all non-mine cells revealed (scan). Loss = mine revealed.
SnakeAndLadder: Win = position == boardSize (exact). No draw. No overshoot.
TicTacToe:      Draw = board full + no winner.
```

---

## 5. Command Pattern -- Undo via Move Stack

Used in TicTacToe and Chess. Same simplified approach: the record IS the command.

### TicTacToe (simple undo)

```java
// Move: row, col, symbol
Stack<Move> moveHistory = new Stack<>();

// On makeMove: push
moveHistory.push(new Move(row, col, symbol));

// On undo: pop + restore
Move last = moveHistory.pop();
board.clearCell(last.row(), last.col());
winTracker.undoMove(last.row(), last.col(), last.symbol());
currentPlayerIndex = 1 - currentPlayerIndex;  // switch back
if (status != GameStatus.IN_PROGRESS) status = GameStatus.IN_PROGRESS;  // resume
```

### Chess (undo with captured piece)

```java
// MoveRecord: fromRow, fromCol, toRow, toCol, movedPiece, capturedPiece
Stack<MoveRecord> moveHistory = new Stack<>();

// On undo: pop + restore both pieces
MoveRecord last = moveHistory.pop();
board.getCell(last.fromRow, last.fromCol).setPiece(last.movedPiece);
board.getCell(last.toRow, last.toCol).setPiece(last.capturedPiece); // null if no capture
```

**Key:** No full Command interface (execute/undo methods) needed. The move record stores enough data to reverse the action. Keep it simple.

---

## 6. Strategy Pattern -- Pluggable Algorithms

### MineSweeper: RevealStrategy

```java
public interface RevealStrategy {
    List<Cell> reveal(Board board, int row, int col);
}

public class CascadeRevealStrategy implements RevealStrategy {
    // BFS flood-fill: reveal cell → if 0 adjacent mines → enqueue neighbors
    // Stops at boundary cells (adjacentMines > 0, revealed but not expanded)
}
```

New reveal mode (e.g., single-cell, no cascade) = new class. Zero changes to Board.

### SnakeAndLadder: Double Strategy

```java
// 1. Dice is pluggable (RiggedDice for testing)
public interface DiceStrategy {
    int roll();
}

// 2. Board setup driven by difficulty
public interface BoardSetupStrategy {
    List<BoardEntity> setup(int boardSize);
}
// EasySetup: few snakes, many ladders
// HardSetup: many snakes, few ladders
```

Board doesn't know about difficulty. New difficulty = new strategy class.

---

## 7. Template Method -- Polymorphic Pieces

Chess uses abstract `Piece` with polymorphic `getValidMoves()`:

```java
public abstract class Piece {
    protected final Color color;
    protected final PieceType type;

    public abstract List<int[]> getValidMoves(Board board);
}

public class Knight extends Piece {
    private static final int[][] JUMPS = {
        {-2,-1},{-2,1},{-1,-2},{-1,2},{1,-2},{1,2},{2,-1},{2,1}
    };

    public List<int[]> getValidMoves(Board board) {
        List<int[]> moves = new ArrayList<>();
        for (int[] jump : JUMPS) {
            int r = row + jump[0], c = col + jump[1];
            if (board.isInBounds(r, c) && !hasFriendlyPiece(board, r, c)) {
                moves.add(new int[]{r, c});
            }
        }
        return moves;
    }
}

// Sliding pieces share a helper
public class Queen extends Piece {
    // All 8 directions (rook + bishop combined)
    public List<int[]> getValidMoves(Board board) {
        return slideMoves(board, ALL_8_DIRECTIONS);
    }
}
```

**Adding a new piece type = new subclass. Zero changes to Game or Board.**

SnakeAndLadder uses the same approach for BoardEntity:

```java
public abstract class BoardEntity {
    protected final int start;
    protected final int end;
    public int getEnd() { return end; }
}
// Snake: end < start. Ladder: end > start. Teleporter: random end.
```

---

## 8. Observer Pattern -- Game Events

Same structure in ALL 4 games:

```java
public interface GameObserver {
    void onGameEvent(GameEvent event, String message);
}

// Game-specific event enums
enum GameEvent {
    // TicTacToe: MOVE_MADE, MOVE_UNDONE, GAME_WON, GAME_DRAW
    // MineSweeper: GAME_STARTED, CELL_REVEALED, CELL_FLAGGED, GAME_WON, GAME_LOST
    // SnakeAndLadder: ROLL, MOVE, SNAKE_BITE, LADDER_CLIMB, WIN
    // Chess: MOVE_MADE, MOVE_UNDONE, CHECK, CHECKMATE, STALEMATE
}

// In Game class -- CopyOnWriteArrayList for safe iteration
private final List<GameObserver> observers = new CopyOnWriteArrayList<>();

// Why CopyOnWriteArrayList?
// Safe iteration during notification even if observers are added/removed concurrently.
// Java: writes copy the array; iterators work on a snapshot.
// C#: use ImmutableList + ImmutableInterlocked.Update for same semantics.
```

---

## 9. Inheritance vs Composition for Game Entities

```
Use INHERITANCE when behavior varies per type:
  Chess pieces:  King/Queen/Rook each have different getValidMoves()
  S&L entities:  Snake/Ladder have different effects on player position

Use COMPOSITION (or plain enums) when only data varies:
  MineSweeper cells:  hasMine, adjacentMines, state (fields, not subclasses)
  TicTacToe cells:    Symbol enum values in an array (X, O, EMPTY)

Decision rule:
  "Does this entity type need its own METHOD implementation?"
    YES → abstract class + subclasses
    NO, just different field values → composition / enum
```

---

## 10. Concurrency -- The Standard Game Toolkit

All 4 games use the exact same pattern:

```java
// 1. Game-level lock (one coarse lock, turn-based games don't need finer)
private final Object lock = new Object();

public boolean makeMove(...) {
    synchronized (lock) { ... }
}

// 2. volatile for game status flag
private volatile GameStatus status;

// 3. CopyOnWriteArrayList for observers
private final List<GameObserver> observers = new CopyOnWriteArrayList<>();

// 4. (Chess only) ConcurrentHashMap for tournament player registry
// 5. (MineSweeper only) AtomicInteger for cross-game statistics
```

**Why one coarse lock?** Turn-based games modify board + game state together. The critical section is small (one move). No benefit from per-cell locking.

---

## 11. Cross-Problem Pattern Matrix

```
                   MineSweeper  TicTacToe  SnakeAndLadder  Chess
Observer              Y            Y            Y           Y
Strategy              Y(reveal)    -            Y(dice+     -
                                                 setup)
Template Method       -            -            -           Y(pieces)
Command (undo)        -            Y            -           Y
Inheritance (entities)-            -            Y(entity)   Y(pieces)
Composition (cells)   Y            Y(enum)      -           -
O(1) win detection    -            Y            -           -
BFS/flood-fill        Y            -            -           -
Simulate-and-verify   -            -            -           Y(check)
Chained resolution    -            -            Y           -
Lazy initialization   Y(mines)     -            -           -
```

---

## 12. Interview Approach (5-minute plan)

```
1. Identify the game type:
   - Board-based with pieces? → Chess approach (Piece hierarchy, Cell grid)
   - Grid reveal? → MineSweeper approach (Cell state machine, RevealStrategy)
   - Linear board with entities? → SnakeAndLadder approach (1D cells, BoardEntity)
   - Simple turn-based grid? → TicTacToe approach (enum grid, WinTracker)

2. Draw the entity model:
   - Game (orchestrator) → Board → Cell/Piece → Player
   - Stack<Move> for undo if needed

3. Start with the game loop:
   - makeMove() → validate → apply → check win/loss → switch turn → notify
   - Single method, synchronized

4. Add patterns from requirements:
   - "Undo last move"           → Command (Move stack)
   - "Different piece types"    → Template Method (abstract + subclasses)
   - "Difficulty levels"        → Strategy (setup/difficulty config)
   - "Notifications on events"  → Observer (CopyOnWriteArrayList)
   - "Optimize win detection"   → WinTracker (O(1) counters)

5. Version progression (great for interview follow-ups):
   TicTacToe: V1 (O(n) scan) → V2 (+undo) → V3 (+O(1) WinTracker)
   MineSweeper: mention first-click safety + cascade BFS as follow-ups
   Chess: basic moves → check detection → checkmate/stalemate → undo → tournament

6. Concurrency: "Game-level lock. Turn-based, one lock is sufficient.
   CopyOnWriteArrayList for observers. volatile for status."
```
