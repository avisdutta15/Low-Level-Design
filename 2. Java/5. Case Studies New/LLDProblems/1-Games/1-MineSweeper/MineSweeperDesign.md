# MineSweeper — LLD

## Table of Contents
- [1. Domain Notes](#1-domain-notes)
- [2. Requirements](#2-requirements)
- [3. Core Entities (Top-Down)](#3-core-entities-top-down)
- [4. Entity Details](#4-entity-details)
- [5. Interaction Flows](#5-interaction-flows)
- [6. Sequence Diagrams](#6-sequence-diagrams)
- [7. Concurrency](#7-concurrency)

---

## 1. Domain Notes

```
A Game is the top-level orchestrator for a single MineSweeper session.
A Board is a 2D grid of Cell objects. Owns mine placement and adjacency calculation.
A Cell knows its position, whether it has a mine, its adjacent mine count, and its state.
  Cell state transitions: HIDDEN -> REVEALED, HIDDEN <-> FLAGGED. REVEALED is terminal.
  Flagged cells cannot be revealed until unflagged.

Mine placement is lazy -- deferred to the first click.
  First click always safe: mines placed excluding the clicked cell + its 8 neighbors (safe zone).
  This guarantees the player's first reveal never hits a mine.

Reveal logic is delegated to a RevealStrategy (Strategy Pattern).
  Default: CascadeRevealStrategy -- BFS flood-fill.
  If the revealed cell has 0 adjacent mines, recursively reveal all neighbors.
  Stops at cells with adjacentMineCount > 0 (boundary cells are revealed but not expanded).
  Board delegates entirely: board.revealCell() -> strategy.reveal()

Win condition: all non-mine cells are revealed.
Loss condition: a mine cell is revealed -> all mines revealed on board.

GameStatisticsObserver is an observer -- reacts to GAME_WON/GAME_LOST events.
  Uses AtomicInteger for thread-safe cross-game tracking.
Game notifies observers on: GAME_STARTED, CELL_REVEALED, CELL_FLAGGED, GAME_WON, GAME_LOST.

Thread-safety: Game-level lock serializes all operations (reveal, flag, win/loss check).
  Per-cell locks are unnecessary since the Game lock already protects all cell mutations.
  Board and Cell have no locking -- all access goes through Game's synchronized block.
```

---

## 2. Requirements

### Functional
1. Configurable board sizes and mine counts via difficulty presets (Easy: 9x9/10, Medium: 16x16/40, Hard: 16x30/99)
2. First click is always safe (never a mine)
3. Revealing a zero-adjacent-mine cell triggers cascade reveal of neighbors (BFS)
4. Players can flag/unflag cells to mark suspected mines
5. Flagged cells cannot be revealed until unflagged
6. Game detects a win when all non-mine cells are revealed
7. Game detects a loss when a mine is revealed
8. Statistics (games played, wins, losses) tracked across multiple games

### Non-Functional
1. OOP with clear separation of concerns
2. Modular and extensible -- new reveal strategies, new observers without modifying core
3. Thread-safe for concurrent access

---

## 3. Core Entities (Top-Down)

```
Game (orchestrator — reveal, flag, win/loss, observers)
  ├── Board (2D grid, mine placement, adjacency calculation)
  │     └── Cell[rows][cols] (row, col, hasMine, adjacentMines, state)
  ├── DifficultyConfig (rows, cols, mineCount — factory from Difficulty enum)
  ├── RevealStrategy (pluggable reveal algorithm)        <-- Strategy Pattern
  │     └── CascadeRevealStrategy (BFS flood-fill — default)
  └── GameObserver (listener interface)                  <-- Observer Pattern
        ├── GameStatistics (tracks wins/losses/gamesPlayed across sessions)
        └── ConsoleLogger (prints events)
```

---

## 4. Entity Details

### Cell

| Field/Method | Description |
|---|---|
| `int row, col` | Position on the grid |
| `boolean hasMine` | Whether this cell contains a mine |
| `int adjacentMines` | Count of neighboring mines (0-8) |
| `CellState state` | HIDDEN, REVEALED, FLAGGED |
| `placeMine()` | Mark as mine |
| `setAdjacentMines(count)` | Set neighbor mine count |
| `reveal() -> boolean` | HIDDEN -> REVEALED. Returns false if not HIDDEN |
| `toggleFlag() -> boolean` | HIDDEN <-> FLAGGED. Returns false if REVEALED |

### Board

| Field/Method | Description |
|---|---|
| `Cell[][] grid` | 2D array of cells |
| `int rows, cols, mineCount` | Dimensions and mine count |
| `RevealStrategy revealStrategy` | Injected -- default CascadeRevealStrategy |
| `boolean minesPlaced` | Guard for lazy placement |
| `getCell(row, col) -> Cell` | Get cell at position |
| `isInBounds(row, col) -> boolean` | Bounds check |
| `placeMines(safeRow, safeCol)` | Lazy -- place mines excluding safe zone (cell + 8 neighbors) |
| `revealCell(row, col) -> List<Cell>` | Delegates to revealStrategy.reveal() |
| `areAllNonMinesRevealed() -> boolean` | Win condition check -- scan entire grid |
| `revealAllMines()` | Called on loss -- reveal every mine cell |

### DifficultyConfig

| Field/Method | Description |
|---|---|
| `int rows, cols, mineCount` | Board configuration |
| `static getConfig(Difficulty) -> DifficultyConfig` | Factory method |

```
Presets:
  EASY   -> 9 rows,  9 cols,  10 mines
  MEDIUM -> 16 rows, 16 cols, 40 mines
  HARD   -> 16 rows, 30 cols, 99 mines

Private constructor -- only created via factory.
```

### RevealStrategy -- Strategy Pattern

```
Why Strategy?
  The reveal algorithm is the core gameplay mechanic.
  Hardcoding BFS cascade inside Board violates Open/Closed.
  Strategy lets us swap behavior without modifying Board.

  Pattern Considered     Verdict
  Strategy               Encapsulates algorithm behind interface. New modes = new class.
  Template Method        Forces Board to be abstract just for reveal -- too heavy.
  Command                Overkill -- we don't need undo/redo or request queuing.
  Decorator              Wrong fit -- "which algorithm" not "wrap existing behavior".

RevealStrategy (interface)
|-- revealCell(Board, row, col) -> List<Cell>
|
|-- CascadeRevealStrategy (default)
|     BFS flood-fill: reveal cell -> if adjacentMines == 0,
|     enqueue neighbors -> reveal each -> expand zeros -> stop at boundaries
|
+-- SingleCellRevealStrategy (extensible -- no cascade)
      Just reveal the one cell, no flood-fill
```

### CascadeRevealStrategy -- Algorithm

```
1. Reveal target cell. If already revealed/flagged -> return empty list.
2. Add to revealed list.
3. If cell has 0 adjacent mines and is not a mine:
   a. BFS: enqueue (row, col)
   b. For each queued cell, check all 8 neighbors:
      -- If in bounds and cell.reveal() succeeds:
        -- Add to revealed list
        -- If neighbor has 0 adjacent mines -> enqueue it (expand)
        -- If neighbor has > 0 adjacent mines -> revealed but NOT expanded (boundary)
4. Return all revealed cells.
```

### Game (orchestrator)

| Field/Method | Description |
|---|---|
| `Board board` | The game board |
| `volatile GameStatus status` | NOT_STARTED, IN_PROGRESS, WON, LOST |
| `CopyOnWriteArrayList<GameObserver> observers` | Registered observers |
| `Object lock` | Game-level lock -- serializes all operations |
| `reveal(row, col) -> List<Cell>` | Validate -> first-click -> reveal -> check win/loss |
| `toggleFlag(row, col) -> boolean` | Validate -> toggle flag -> notify |
| `subscribe(observer)` | Add observer |
| `unsubscribe(observer)` | Remove observer |
| `notifyObservers(eventType)` | Fire event to all observers |

### GameObserver -- Observer Pattern

```
Why Observer?
  Game directly calling statistics.recordWin() doesn't scale.
  With Observer, adding a logger, achievement tracker, or sound system
  is just a new class + subscribe(). Zero changes to Game.

GameObserver (interface)
|-- notify(GameEvent eventType)

GameEvent (enum)
|-- GAME_STARTED, CELL_REVEALED, CELL_FLAGGED, GAME_WON, GAME_LOST

Concrete Observers:
|-- GameStatisticsObserver  -- tracks wins/losses/gamesPlayed (AtomicInteger)
|-- ConsoleObserver         -- prints "[LOG] GAME_WON" etc.

Game (as subject):
|-- CopyOnWriteArrayList<GameObserver> observers
|-- subscribe(observer), unsubscribe(observer)
|-- notifyObservers(event) -- iterates CopyOnWriteArrayList directly

Who fires:
|-- Game.reveal()     -> GAME_STARTED (first click), CELL_REVEALED, GAME_WON, GAME_LOST
|-- Game.toggleFlag() -> CELL_FLAGGED
```

### GameStatisticsObserver

| Field/Method | Description |
|---|---|
| `AtomicInteger gamesPlayed` | Total games |
| `AtomicInteger wins` | Total wins |
| `AtomicInteger losses` | Total losses |
| `notify(eventType)` | GAME_WON -> wins++, games++. GAME_LOST -> losses++, games++ |

### Enums

```
Difficulty:    EASY, MEDIUM, HARD
CellState:     HIDDEN, REVEALED, FLAGGED
GameStatus:    NOT_STARTED, IN_PROGRESS, WON, LOST
GameEvent:     GAME_STARTED, CELL_REVEALED, CELL_FLAGGED, GAME_WON, GAME_LOST
```

---

## 5. Interaction Flows

### First Click (Lazy Mine Placement)

```
1. Player calls reveal(row, col)
2. Game checks status == NOT_STARTED
3. board.placeMines(row, col):
   a. Build safe zone: clicked cell + 8 neighbors
   b. Place mines randomly outside safe zone
   c. Calculate adjacentMines for every non-mine cell
4. status -> IN_PROGRESS
5. notifyObservers(GAME_STARTED)
6. Continue with normal reveal
```

### Reveal

```
1. Validate: game not over, cell in bounds, cell not FLAGGED
2. If first click -> placeMines + start game (see above)
3. board.revealCell(row, col) -> delegates to CascadeRevealStrategy:
   a. Reveal target cell
   b. If adjacentMines == 0 -> BFS flood-fill neighbors
   c. Return all revealed cells
4. notifyObservers(CELL_REVEALED)
5. Check loss: if cell.hasMine()
   -> board.revealAllMines()
   -> status = LOST
   -> notifyObservers(GAME_LOST)
6. Check win: if areAllNonMinesRevealed()
   -> status = WON
   -> notifyObservers(GAME_WON)
```

### Flag / Unflag

```
1. Validate: game not over, cell in bounds
2. cell.toggleFlag():
   -- HIDDEN -> FLAGGED
   -- FLAGGED -> HIDDEN
   -- REVEALED -> returns false (can't flag a revealed cell)
3. notifyObservers(CELL_FLAGGED)
```

### Win / Loss

```
Win:  every non-mine cell is REVEALED -> GAME_WON
Loss: player reveals a mine -> GAME_LOST -> all mines revealed on board
```

### Cascade Reveal Visual Example

```
Board (3x3, 1 mine at [2,2]):

Adjacent mine counts:        After clicking (0,0):
  0  0  0                      _  _  _       <-- all revealed (cascade)
  0  1  1                      _  1  1       <-- boundary cells revealed
  0  1  *                      _  1  .       <-- mine stays hidden

Click (0,0): adjacentMines=0 -> BFS expands
  -> reveals (0,1), (1,0) -> both 0 -> expand
  -> reveals (0,2), (1,1), (1,2), (2,0), (2,1) -> non-zero stop expanding
  -> 8 cells revealed in one click
```

---

## 6. Sequence Diagrams

-- Reveal Flow
![completerevealflow.png](completerevealflow.png)
-- Flag Flow
![completeflagflow.png](completeflagflow.png)

---

## 7. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `Game.lock` | synchronized block | Serializes all game operations |
| `observers` | CopyOnWriteArrayList | Safe iteration during notification |
| `GameStatisticsObserver` | AtomicInteger | Lock-free cross-game stats |
| `GameStatus` | volatile | Visibility across threads |

### Why Game-level lock, not per-Cell locks?

```
All operations (reveal, flag, win/loss check) need consistent board state.
A reveal can cascade across many cells, and win detection scans the entire board.
Per-cell locking would require careful ordering and add complexity with no benefit.
MineSweeper is inherently turn-based. One lock keeps it simple.
```

### Why AtomicInteger in GameStatisticsObserver?

```
GameStatisticsObserver only does simple increments.
AtomicInteger is lock-free and sufficient.
No need for a full synchronized block for single-field updates.
Stats are shared across Game instances -- survives game restarts.
```
