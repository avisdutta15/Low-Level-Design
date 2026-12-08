# Chess — LLD

## Table of Contents
- [1. Domain Notes](#1-domain-notes)
- [2. Requirements](#2-requirements)
- [3. Core Entities (Top-Down)](#3-core-entities-top-down)
- [4. Entity Details](#4-entity-details)
- [5. Interaction Flows](#5-interaction-flows)
- [6. Concurrency](#6-concurrency)

---

## 1. Domain Notes

```
A Game is the orchestrator for a single chess match between two Players.
A Board is an 8x8 grid of Cells. Each Cell holds an optional Piece.
A Piece is abstract. Concrete: King, Queen, Rook, Bishop, Knight, Pawn.
  Each piece knows its color and how to generate valid moves via getValidMoves(board).
  Sliding pieces (Queen, Rook, Bishop) generate moves along directions, stopping at boundaries or other pieces.
  Knight jumps. Pawn has special forward/capture logic.

Move validation:
  1. Piece must belong to current player
  2. Target must be in piece's valid moves
  3. After the move, the player's own king must NOT be in check
     -- Simulate the move, check if king is attacked, undo if invalid
  This is the "can't move into check" rule.

Check: the current player's king is under attack by any opponent piece.
Checkmate: king is in check AND no legal move can escape it.
Stalemate: king is NOT in check but no legal move exists -- draw.

Move history uses a Stack of MoveRecord (from, to, movedPiece, capturedPiece).
  Undo pops the record, restores the piece positions.
  Command Pattern simplified -- same as TicTacToe.

Tournament extension:
  A Tournament manages multiple Players and Games.
  Each Player has a rank (ELO-like integer rating).
  After a game: winner gains points, loser loses points.
  Tournament tracks standings (sorted by rank).

Observer: GameObserver notified on MOVE_MADE, MOVE_UNDONE, CHECK, CHECKMATE, STALEMATE.
Thread-safety: Game-level lock serializes all operations.
```

---

## 2. Requirements

### Functional
1. 8x8 board with standard chess piece placement
2. Two players alternate turns (white goes first)
3. Each piece type has its own movement rules
4. Move validation: legal moves only (no moving into check)
5. Check detection: notify when king is under attack
6. Checkmate detection: game over, attacker wins
7. Stalemate detection: game over, draw
8. Capture: moving to a cell with an opponent piece removes it
9. Undo last move (restores captured piece if any)
10. Tournament: track player ranks, update after each game

### Non-Functional
1. OOP with clear separation -- each piece type owns its move logic
2. Extensible -- new piece types, new game modes
3. Thread-safe for concurrent access

---

## 3. Core Entities (Top-Down)

```
Tournament (manages players, games, rankings)
  |-- Map<String, Player> players (id -> Player with rank)
  |-- List<Game> gameHistory
  |
  +-- Game (orchestrator -- move, undo, check/checkmate/stalemate)
        |-- Board (8x8 grid of Cells)
        |     +-- Cell[8][8] (row, col, optional Piece)
        |-- Player[2] (name, color, rank)
        |-- Piece hierarchy (abstract)                    <-- Template Method
        |     |-- King    (1 step any direction)
        |     |-- Queen   (sliding: all 8 directions)
        |     |-- Rook    (sliding: horizontal + vertical)
        |     |-- Bishop  (sliding: diagonal)
        |     |-- Knight  (L-shape jumps)
        |     +-- Pawn    (forward, capture diagonal)
        |-- Stack<MoveRecord> (move history for undo)     <-- Command Pattern
        +-- GameObserver (listener interface)              <-- Observer Pattern
              +-- ConsoleObserver (prints events)
```

---

## 4. Entity Details

### Cell

| Field/Method | Description |
|---|---|
| `int row, col` | Position (0-7) |
| `Piece piece` | Nullable -- the piece occupying this cell |
| `isEmpty() -> boolean` | piece == null |
| `setPiece(Piece) / clearPiece()` | Place or remove a piece |

### Piece (abstract) -- Template Method Pattern

| Field/Method | Description |
|---|---|
| `Color color` | WHITE or BLACK |
| `PieceType type` | KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN |
| `abstract getValidMoves(Board) -> List<int[]>` | Each subclass defines its own movement rules |

```
Why abstract class with getValidMoves()?
  Each piece type has fundamentally different movement logic.
  Putting all logic in one class with switch/case violates Open/Closed.
  Adding a new piece = new subclass, zero changes to existing code.

  This is Template Method in spirit -- the "algorithm" is:
  1. Generate candidate squares based on piece rules
  2. Filter out squares with friendly pieces
  Board and Game handle check validation separately.

Sliding pieces (Queen, Rook, Bishop):
  Share a helper: slideMoves(board, directions)
  Loop in each direction until out of bounds, hit friendly piece, or capture enemy.

Movement rules:
  King:    1 step in all 8 directions
  Queen:   slide in all 8 directions (rook + bishop combined)
  Rook:    slide horizontally and vertically (4 directions)
  Bishop:  slide diagonally (4 directions)
  Knight:  L-shape: 8 possible jumps, can hop over pieces
  Pawn:    1 forward (2 from start row), capture diagonally forward
```

### Board

| Field/Method | Description |
|---|---|
| `Cell[][] grid` | 8x8 grid |
| `getCell(row, col) -> Cell` | Get cell at position |
| `isInBounds(row, col) -> boolean` | 0 <= row,col < 8 |
| `initializeBoard()` | Standard chess setup |
| `findKing(Color) -> int[]` | Scan board for king of given color |
| `isSquareAttacked(row, col, attackerColor) -> boolean` | Check if any piece of attackerColor can reach (row,col) |
| `getAllPieces(Color) -> List<Piece, row, col>` | All pieces of a color with their positions |

### Player

| Field/Method | Description |
|---|---|
| `String id` | Unique identifier |
| `String name` | Display name |
| `Color color` | WHITE or BLACK |
| `int rank` | ELO-like rating (default 1200) |

### MoveRecord (immutable -- for undo stack)

| Field/Method | Description |
|---|---|
| `int fromRow, fromCol` | Source cell |
| `int toRow, toCol` | Destination cell |
| `Piece movedPiece` | The piece that moved |
| `Piece capturedPiece` | Nullable -- piece that was captured |

```
Undo: restore movedPiece to (fromRow, fromCol), restore capturedPiece to (toRow, toCol).
Same Command Pattern as TicTacToe -- MoveRecord IS the command.
```

### Game (orchestrator)

| Field/Method | Description |
|---|---|
| `Board board` | The chess board |
| `Player[] players` | [0]=WHITE, [1]=BLACK |
| `int currentPlayerIndex` | Alternates 0/1 |
| `Stack<MoveRecord> moveHistory` | For undo |
| `volatile GameStatus status` | IN_PROGRESS, WHITE_WON, BLACK_WON, STALEMATE |
| `CopyOnWriteArrayList<GameObserver> observers` | Listeners |
| `Object lock` | Game-level lock |
| `makeMove(fromRow, fromCol, toRow, toCol) -> boolean` | Validate -> move -> check/checkmate/stalemate |
| `undo() -> boolean` | Pop and restore |
| `isInCheck(Color) -> boolean` | Is this color's king under attack? |
| `hasLegalMoves(Color) -> boolean` | Can this color make any legal move? |

### GameObserver -- Observer Pattern

```
GameObserver (interface)
|-- onGameEvent(GameEvent event, String message)

GameEvent (enum)
|-- MOVE_MADE, MOVE_UNDONE, CHECK, CHECKMATE, STALEMATE

ConsoleObserver -- prints events
```

### Tournament

| Field/Method | Description |
|---|---|
| `Map<String, Player> players` | Registered players |
| `List<Game> gameHistory` | Completed games |
| `int kFactor` | How much rank changes per game (default 32) |
| `registerPlayer(Player)` | Add player |
| `createGame(playerId1, playerId2) -> Game` | Create a match |
| `recordResult(Game, GameStatus)` | Update ranks based on outcome |
| `getStandings() -> List<Player>` | Players sorted by rank descending |

```
Rank update (simplified ELO):
  Winner: rank += kFactor
  Loser:  rank -= kFactor
  Draw:   no change
```

### Enums

```
Color:       WHITE, BLACK
PieceType:   KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN
GameStatus:  IN_PROGRESS, WHITE_WON, BLACK_WON, STALEMATE
GameEvent:   MOVE_MADE, MOVE_UNDONE, CHECK, CHECKMATE, STALEMATE
```

---

## 5. Interaction Flows

### Make Move

```
1. Validate: game in progress, cell in bounds
2. Get piece at (fromRow, fromCol) -- must exist and belong to current player
3. Get piece's valid moves via piece.getValidMoves(board)
4. Check (toRow, toCol) is in the valid move list
5. Simulate the move:
   a. Save capturedPiece = board.getCell(toRow, toCol).getPiece()
   b. Move the piece on the board
6. Check legality: is current player's king in check after the move?
   -- If yes -> undo the simulation, return false (illegal move)
7. Push MoveRecord(from, to, piece, captured) onto history
8. Check opponent state:
   a. isInCheck(opponentColor)?
      -- If yes + no legal moves -> CHECKMATE, current player wins
      -- If yes + has legal moves -> CHECK (notify)
   b. Not in check + no legal moves -> STALEMATE (draw)
9. Switch turn
10. notifyObservers(MOVE_MADE)
```

### Undo

```
1. Pop last MoveRecord from stack
2. Restore movedPiece to (fromRow, fromCol)
3. Restore capturedPiece to (toRow, toCol) -- or clear if null
4. If game was over -> status = IN_PROGRESS
5. Switch turn back
6. notifyObservers(MOVE_UNDONE)
```

### Check Detection

```
isInCheck(Color):
  1. Find king position for that color
  2. board.isSquareAttacked(kingRow, kingCol, opponentColor)
     -- For each opponent piece, check if king's position is in its valid moves
     -- If any -> king is in check

isSquareAttacked(row, col, attackerColor):
  For each piece of attackerColor on the board:
    If (row, col) is in piece.getValidMoves(board) -> true
  return false
```

### Checkmate vs Stalemate

```
After a move, check the OPPONENT:
  1. isInCheck(opponent)?
     YES + !hasLegalMoves(opponent) -> CHECKMATE
     YES + hasLegalMoves(opponent)  -> CHECK (game continues)
  2. !isInCheck(opponent)?
     !hasLegalMoves(opponent) -> STALEMATE (draw)
     hasLegalMoves(opponent)  -> normal (game continues)

hasLegalMoves(Color):
  For each piece of that color:
    For each valid move of that piece:
      Simulate move -> still in check? If not -> has at least one legal move
  No legal move found -> false
```

### Tournament Flow

```
1. registerPlayer(player) for each participant
2. createGame(p1Id, p2Id) -> Game (p1=WHITE, p2=BLACK)
3. Players play the game via game.makeMove(...)
4. Game ends (CHECKMATE or STALEMATE)
5. recordResult(game, status):
   -- WHITE_WON: white.rank += kFactor, black.rank -= kFactor
   -- BLACK_WON: black.rank += kFactor, white.rank -= kFactor
   -- STALEMATE: no change
6. getStandings() -> sorted by rank
```

---

## 6. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `Game.lock` | synchronized block | Serializes makeMove and undo |
| `observers` | CopyOnWriteArrayList | Safe iteration during notification |
| `GameStatus` | volatile | Visibility across threads |
| `Tournament.players` | ConcurrentHashMap | Thread-safe player registry |

```
Why Game-level lock?
  Turn-based game. Move + check detection + checkmate scan must be atomic.
  Simulating a move to verify legality requires consistent board state.
  One lock keeps it simple.
```

### Project Structure
```
Chess/
|-- entities/
|   |-- Cell.java
|   |-- Board.java           (8x8 grid, setup, findKing, isSquareAttacked)
|   |-- Player.java          (name, color, rank)
|   |-- MoveRecord.java      (from, to, movedPiece, capturedPiece)
|   |-- Game.java            (orchestrator: makeMove, undo, check/checkmate)
|   +-- Tournament.java      (manage players, games, rankings)
|-- pieces/
|   |-- Piece.java           (abstract: color, type, getValidMoves)
|   |-- King.java
|   |-- Queen.java
|   |-- Rook.java
|   |-- Bishop.java
|   |-- Knight.java
|   +-- Pawn.java
|-- enums/
|   |-- Color.java           (WHITE, BLACK)
|   |-- PieceType.java       (KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN)
|   |-- GameStatus.java      (IN_PROGRESS, WHITE_WON, BLACK_WON, STALEMATE)
|   +-- GameEvent.java       (MOVE_MADE, MOVE_UNDONE, CHECK, CHECKMATE, STALEMATE)
|-- observer/
|   |-- GameObserver.java    (interface)
|   +-- ConsoleObserver.java
|-- Main.java
+-- ChessDesign.md
```
