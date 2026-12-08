# Tic Tac Toe -- LLD

## Table of Contents
- [1. Domain Notes](#1-domain-notes)
- [2. Requirements](#2-requirements)
- [3. Core Entities (Top-Down)](#3-core-entities-top-down)
- [4. Entity Details](#4-entity-details)
- [5. Interaction Flows (V1 / V2 / V3)](#5-interaction-flows)
- [6. Concurrency](#6-concurrency)

---

## 1. Domain Notes

```
A Game is the top-level orchestrator for a single Tic Tac Toe session.
A Board is a 2D grid (default 3x3). Cells hold a Symbol (X, O, or EMPTY).
Two Players alternate turns. Each Player has a name and a Symbol (X or O).
  The player with X always goes first.

A Move records (row, col, symbol) -- immutable snapshot of a placed mark.
  Moves are pushed onto a Stack for undo support.

Undo uses the Command Pattern (via Move stack):
  Game.undo() pops the last move, clears the cell, and switches turn back.
  Each undo restores the board to the exact previous state.
  Cannot undo past the beginning (empty stack).

Win detection uses O(1) tracking -- no board scanning after each move.
  WinTracker maintains counts per row, per col, main diagonal, anti diagonal.
  Player X adds +1, Player O adds -1.
  If any counter reaches +boardSize -> X wins. If -boardSize -> O wins.
  On undo, the counter is decremented/incremented back.

Draw: all cells filled and no winner.
Game status: IN_PROGRESS, X_WON, O_WON, DRAW.

Observer pattern: GameObserver notified on MOVE_MADE, MOVE_UNDONE, GAME_WON, GAME_DRAW.
  ConsoleObserver prints events. Extensible for UI, network, etc.

Thread-safety: Game-level lock serializes all operations.
  Turn-based game -- one lock is sufficient.
```

---

## 2. Requirements

### Functional
1. Two players alternate placing X and O on a board
2. Configurable board size (default 3x3)
3. Win detection: row, column, or diagonal filled with same symbol
4. Draw detection: board full with no winner
5. Undo last move -- restores board and switches turn back
6. Multiple undos supported (full move history)
7. Cannot place on occupied cell
8. Cannot act after game is over (except undo to resume)

### Non-Functional
1. OOP with clear separation of concerns
2. O(1) win detection (no board scanning)
3. Thread-safe for concurrent access
4. Extensible -- new observers, board sizes

---

## 3. Core Entities (Top-Down)

```
Game (orchestrator -- makeMove, undo, win/draw detection, observers)
  |-- Board (2D grid, place/clear symbol)
  |-- Player[2] (name, symbol)
  |-- WinTracker (O(1) win check via row/col/diagonal counters)
  |-- Stack<Move> (move history for undo)                  <-- Command Pattern
  |-- GameObserver (listener interface)                    <-- Observer Pattern
  |     |-- ConsoleObserver (prints events)
  |     +-- (extensible: UI, network, etc.)
  +-- Enums: Symbol (X, O, EMPTY), GameStatus (IN_PROGRESS, X_WON, O_WON, DRAW)
```

---

## 4. Entity Details

### Board

| Field/Method | Description |
|---|---|
| `Symbol[][] grid` | 2D array, initialized to EMPTY |
| `int size` | Board dimension (default 3) |
| `int filledCells` | Counter for draw detection |
| `placeSymbol(row, col, symbol) -> boolean` | Place if EMPTY, increment filledCells. Returns false if occupied |
| `clearCell(row, col)` | Set back to EMPTY, decrement filledCells (for undo) |
| `getSymbol(row, col) -> Symbol` | Read cell |
| `isFull() -> boolean` | filledCells == size * size |
| `isInBounds(row, col) -> boolean` | Bounds check |

### Player

| Field/Method | Description |
|---|---|
| `String name` | Player name |
| `Symbol symbol` | X or O |

### Move (immutable -- for undo stack)

| Field/Method | Description |
|---|---|
| `int row, col` | Where the mark was placed |
| `Symbol symbol` | Which symbol was placed |

```
Move is a simple record of what happened.
Pushed onto Stack on makeMove, popped on undo.
This is the Command Pattern simplified -- the Move IS the command.
No need for a full Command interface with execute/undo methods
because the undo logic is trivial: clear the cell at (row, col).
```

### WinTracker (O(1) win detection)

| Field/Method | Description |
|---|---|
| `int[] rowCounts` | Sum per row |
| `int[] colCounts` | Sum per column |
| `int diagCount` | Main diagonal sum (row == col) |
| `int antiDiagCount` | Anti diagonal sum (row + col == size - 1) |
| `int boardSize` | For win threshold |
| `recordMove(row, col, symbol)` | Add +1 for X, -1 for O to relevant counters |
| `undoMove(row, col, symbol)` | Reverse: -1 for X, +1 for O |
| `checkWin(row, col) -> Symbol` | If any counter == +size -> X. If -size -> O. Else EMPTY (no win) |

```
How it works:
  X adds +1, O adds -1 to the row, col, and diagonal counters.
  If rowCounts[row] == +3 -> X filled that row -> X wins.
  If colCounts[col] == -3 -> O filled that column -> O wins.
  Only need to check the counters affected by the last move.
  
  On undo: reverse the delta. Counter goes back to previous value.
  
  O(1) per move, O(1) per check. No scanning.
```

### Game (orchestrator)

| Field/Method | Description |
|---|---|
| `Board board` | The game board |
| `Player[] players` | Two players, index 0 = X, index 1 = O |
| `int currentPlayerIndex` | Alternates 0/1 |
| `Stack<Move> moveHistory` | For undo |
| `WinTracker winTracker` | O(1) win detection |
| `volatile GameStatus status` | IN_PROGRESS, X_WON, O_WON, DRAW |
| `CopyOnWriteArrayList<GameObserver> observers` | Registered observers |
| `Object lock` | Game-level lock |
| `makeMove(row, col) -> boolean` | Validate -> place -> check win/draw -> push to history -> switch turn |
| `undo() -> boolean` | Pop last move -> clear cell -> undo win tracker -> switch turn back |
| `subscribe(observer)` | Add observer |
| `unsubscribe(observer)` | Remove observer |

### GameObserver -- Observer Pattern

```
Why Observer?
  Decouple game events from consumers.
  Adding a network broadcaster or UI updater = new class + subscribe().
  Zero changes to Game.

GameObserver (interface)
|-- onGameEvent(GameEvent event, String message)

GameEvent (enum)
|-- MOVE_MADE, MOVE_UNDONE, GAME_WON, GAME_DRAW

Concrete:
|-- ConsoleObserver -- prints events to console
```

### Enums

```
Symbol:      X, O, EMPTY
GameStatus:  IN_PROGRESS, X_WON, O_WON, DRAW
GameEvent:   MOVE_MADE, MOVE_UNDONE, GAME_WON, GAME_DRAW
```

---

## 5. Interaction Flows

### makeMove V1 -- Simple (start here in interview)

```
O(n) win check via board scan. No undo. Observer notifications included.

1. Validate: game not over, cell in bounds
2. board.placeSymbol(row, col, currentPlayer.symbol) -- returns false if occupied
3. board.checkWin(row, col) -- scan row, col, diags of last move for match
   -- If winner found -> set status, notifyObservers(GAME_WON), return
4. board.isFull() -> status = DRAW, notifyObservers(GAME_DRAW), return
5. notifyObservers(MOVE_MADE)
6. Switch turn: currentPlayerIndex = 1 - currentPlayerIndex

board.checkWin(row, col):
  -- Scan row: all cells in grid[row][*] == symbol?
  -- Scan col: all cells in grid[*][col] == symbol?
  -- If row == col: scan main diagonal grid[i][i]
  -- If row + col == size-1: scan anti-diagonal grid[i][size-1-i]
  -- O(n) per call, fine for 3x3
```

### makeMove V2 -- + Undo (follow-up: "How to add undo?")

```
Same as V1, plus one line after placeSymbol:
  moveHistory.push(new Move(row, col, symbol))

undo():
  1. Pop last Move from stack
  2. board.clearCell(row, col)
  3. If game was over -> status = IN_PROGRESS (resume)
  4. Switch turn back: currentPlayerIndex = (symbol == X) ? 0 : 1
  5. notifyObservers(MOVE_UNDONE)
  
  This is Command Pattern simplified -- Move IS the command.
  No full Command interface needed because undo is trivial: clear the cell.
```

### makeMove V3 -- + O(1) WinTracker (follow-up: "Optimize win check?")

```
Same as V2, but replace board.checkWin() with:
  1. winTracker.recordMove(row, col, symbol)  -- update counters
  2. winTracker.checkWin(row, col)            -- O(1) check

undo() also adds:
  -- winTracker.undoMove(row, col, symbol)  -- reverse counters
```

### Undo resuming a finished game

```
Game over (X_WON) -> undo() -> status back to IN_PROGRESS
  -> the winning move is removed
  -> it's now the winner's turn again (they get to make a different move)
This allows "what if" exploration after a game ends.
```

---

### WinTracker -- Worked Example

```
3x3 board. X = +1, O = -1. Win when any counter reaches +3 or -3.

Initial state:
  rowCounts = [0, 0, 0]    colCounts = [0, 0, 0]
  diagCount = 0             antiDiagCount = 0

Move 1: X at (0,0) -- row=0, col=0, on main diagonal (0==0)
  rowCounts  = [+1, 0, 0]
  colCounts  = [+1, 0, 0]
  diagCount  = +1
  checkWin(0,0): max abs = 1, no win

Move 2: O at (1,1) -- row=1, col=1, on BOTH diagonals (1==1, 1+1==2)
  rowCounts  = [+1, -1, 0]
  colCounts  = [+1, -1, 0]
  diagCount  = +1 + (-1) = 0
  antiDiagCount = -1
  checkWin(1,1): max abs = 1, no win

Move 3: X at (0,1) -- row=0, col=1
  rowCounts  = [+2, -1, 0]
  colCounts  = [+1, 0, 0]       (colCounts[1] = -1 + 1 = 0)
  checkWin(0,1): rowCounts[0]=+2 != 3, no win

Move 4: O at (2,0) -- row=2, col=0, on anti-diagonal (2+0==2)
  rowCounts  = [+2, -1, -1]
  colCounts  = [0, 0, 0]        (colCounts[0] = +1 + (-1) = 0)
  antiDiagCount = -1 + (-1) = -2
  checkWin(2,0): antiDiagCount=-2 != -3, no win

Move 5: X at (0,2) -- row=0, col=2, on anti-diagonal (0+2==2)
  rowCounts  = [+3, -1, -1]     <--- +3 == boardSize!
  colCounts  = [0, 0, +1]
  antiDiagCount = -2 + 1 = -1
  checkWin(0,2): rowCounts[0] = +3 == boardSize -> X WINS!

  Only checked: rowCounts[0], colCounts[2], antiDiagCount
  O(1) -- no scanning.

Now undo Move 5: X at (0,2)
  rowCounts[0] -= 1 -> [+2, -1, -1]
  colCounts[2] -= 1 -> [0, 0, 0]
  antiDiagCount += 1 -> -2 + 1 = ... wait, we subtract delta:
    delta(X) = +1, so we subtract +1: antiDiagCount = -1 - (+1) = ... 
    
  Actually: undoMove reverses recordMove.
    recordMove added +1, so undoMove subtracts +1.
    rowCounts[0] = +3 - 1 = +2
    colCounts[2] = +1 - 1 = 0
    antiDiagCount = -1 - 1 = -2
  Board is back to state after Move 4. Game resumes, X's turn.
```

---

## 6. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `Game.lock` | synchronized block | Serializes makeMove and undo |
| `observers` | CopyOnWriteArrayList | Safe iteration during notification |
| `GameStatus` | volatile | Visibility across threads |

```
Why Game-level lock?
  Turn-based game. makeMove and undo both modify board + winTracker + history.
  One lock keeps it simple. No per-cell locking needed.
```

### Project Structure
```
_23_TicTacToe/
|-- entities/
|   |-- Board.java          (2D grid, place/clear)
|   |-- Player.java         (name, symbol)
|   |-- Move.java           (immutable: row, col, symbol)
|   |-- WinTracker.java     (O(1) row/col/diagonal counters)
|   +-- Game.java           (orchestrator: makeMove, undo, observers)
|-- enums/
|   |-- Symbol.java         (X, O, EMPTY)
|   |-- GameStatus.java     (IN_PROGRESS, X_WON, O_WON, DRAW)
|   +-- GameEvent.java      (MOVE_MADE, MOVE_UNDONE, GAME_WON, GAME_DRAW)
|-- observer/
|   |-- GameObserver.java   (interface)
|   +-- ConsoleObserver.java
|-- Main.java
+-- TicTacToe_Design.md
```
