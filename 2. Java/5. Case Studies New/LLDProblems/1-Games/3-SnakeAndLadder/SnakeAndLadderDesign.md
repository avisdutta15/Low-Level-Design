# Snake and Ladder -- LLD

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
A Game is the orchestrator for a single Snake and Ladder session.
A Board has N cells (default 100, scalable). Cell 1 is start, cell N is finish.
  Cells can have a BoardEntity: Snake (moves player DOWN) or Ladder (moves player UP).
  BoardEntity is abstract -- extensible for new types (e.g. PowerUp, Teleporter).

Players take turns rolling a Dice.
  A Dice is a strategy -- pluggable. Default: standard 1-6 random.
  Can inject a rigged dice for testing or different dice types.

Movement rules:
  1. Player rolls dice, moves forward by that amount
  2. If new position > boardSize, player stays (no overshoot)
  3. If new position has a Snake, player slides down to snake's tail
  4. If new position has a Ladder, player climbs up to ladder's top
  5. Chained entities: if you land on a snake that drops you onto a ladder (or vice versa),
     you follow that too. Loop until no entity or already visited (safety).

Win: first player to reach exactly cell N wins.
  No overshoot -- if you're at 98 and roll 5, you stay at 98.

Difficulty (Strategy Pattern):
  BoardSetupStrategy configures snakes and ladders based on difficulty.
  EASY:   few short snakes, many long ladders
  MEDIUM: balanced snakes and ladders
  HARD:   many long snakes, few short ladders
  Board doesn't know about difficulty -- it receives a list of entities.
  New difficulty = new strategy class. Open/Closed.

Observer: GameObserver notified on ROLL, MOVE, SNAKE_BITE, LADDER_CLIMB, WIN.
Thread-safety: Game-level lock serializes all operations.
```

---

## 2. Requirements

### Functional
1. Scalable board size (default 100, configurable)
2. N players (2+), take turns in order
3. Standard dice roll (1-6), pluggable dice strategy
4. Snakes move player down, ladders move player up
5. No overshoot -- must land exactly on final cell to win
6. Chained entities supported (snake -> ladder -> ...)
7. First player to reach final cell wins
8. Difficulty presets configure snake/ladder placement
9. Observer notifications on game events

### Non-Functional
1. OOP with clear separation of concerns
2. Extensible -- new board entities, dice types, difficulty levels
3. Board size independent of entity placement logic
4. Thread-safe

---

## 3. Core Entities (Top-Down)

```
Game (orchestrator -- roll, move, check win, observers)
  |-- Board (N cells, each cell optionally has a BoardEntity)
  |     |-- Cell[1..N] (position, optional BoardEntity)
  |     |-- BoardEntity (abstract)                          <-- Extensible
  |     |     |-- Snake (start -> end, where end < start)
  |     |     +-- Ladder (start -> end, where end > start)
  |     +-- BoardSetupStrategy (configures entities)        <-- Strategy Pattern
  |           |-- EasySetup
  |           |-- MediumSetup
  |           +-- HardSetup
  |-- Player[] (name, position)
  |-- DiceStrategy (pluggable dice)                         <-- Strategy Pattern
  |     +-- StandardDice (1-6 random)
  +-- GameObserver (listener interface)                     <-- Observer Pattern
        +-- ConsoleObserver (prints events)
```

---

## 4. Entity Details

### Cell

| Field/Method | Description |
|---|---|
| `int position` | 1-indexed cell number |
| `BoardEntity entity` | Nullable -- snake or ladder on this cell |

### BoardEntity (abstract) -- extensible for new entity types

| Field/Method | Description |
|---|---|
| `int start` | Where the entity begins (cell position) |
| `int end` | Where the entity takes you |
| `getEnd() -> int` | Destination after landing on this entity |

```
Snake:  start > end (moves player down)
Ladder: start < end (moves player up)

Extensibility: add Teleporter (random destination), PowerUp (extra turn), etc.
Just extend BoardEntity with a new end calculation.
```

### Board

| Field/Method | Description |
|---|---|
| `Cell[] cells` | 1-indexed array of cells (cells[0] unused) |
| `int size` | Total cells (default 100) |
| `getCell(position) -> Cell` | Get cell at position |
| `hasEntity(position) -> boolean` | Check if cell has a snake or ladder |
| `getEntityEnd(position) -> int` | Where the entity takes you |

### BoardSetupStrategy -- Strategy Pattern

```
Why Strategy?
  Snake/ladder placement is the variable part.
  Board shouldn't know about difficulty -- it just receives entities.
  New difficulty = new class. Zero changes to Board or Game.

BoardSetupStrategy (interface)
|-- setup(boardSize) -> List<BoardEntity>
|
|-- EasySetup     -- few short snakes (drop 5-15), many long ladders (climb 20-40)
|-- MediumSetup   -- balanced
+-- HardSetup     -- many long snakes (drop 20-50), few short ladders (climb 5-15)
```

### Player

| Field/Method | Description |
|---|---|
| `String name` | Player name |
| `int position` | Current cell (starts at 0 = off-board, first roll enters at dice value) |

### DiceStrategy -- Strategy Pattern

```
Why Strategy?
  Different games use different dice (single die, double dice, rigged for testing).
  Injecting a predictable dice makes testing deterministic.

DiceStrategy (interface)
|-- roll() -> int
|
|-- StandardDice (1-6 random)
+-- (extensible: DoubleDice, RiggedDice for testing)
```

### Game (orchestrator)

| Field/Method | Description |
|---|---|
| `Board board` | The game board |
| `List<Player> players` | All players |
| `int currentPlayerIndex` | Whose turn |
| `DiceStrategy dice` | Pluggable dice |
| `volatile boolean gameOver` | Win flag |
| `Player winner` | Who won |
| `CopyOnWriteArrayList<GameObserver> observers` | Listeners |
| `Object lock` | Game-level lock |
| `playTurn() -> boolean` | Roll -> move -> check entities -> check win -> next turn |

### GameObserver -- Observer Pattern

```
GameObserver (interface)
|-- onGameEvent(GameEvent event, String message)

GameEvent (enum)
|-- ROLL, MOVE, SNAKE_BITE, LADDER_CLIMB, WIN

ConsoleObserver -- prints events
```

### Enums

```
Difficulty:  EASY, MEDIUM, HARD
GameEvent:   ROLL, MOVE, SNAKE_BITE, LADDER_CLIMB, WIN
```

---

## 5. Interaction Flows

### Play Turn

```
1. Get current player
2. dice.roll() -> diceValue
3. newPos = player.position + diceValue
4. If newPos > boardSize -> stay (no overshoot), notify ROLL, next turn
5. player.position = newPos, notify MOVE
6. Resolve entities (chained):
   while cell at player.position has an entity:
     if Snake -> notify SNAKE_BITE, player.position = snake.end
     if Ladder -> notify LADDER_CLIMB, player.position = ladder.end
     (safety: break if visited same position to prevent infinite loops)
7. Check win: player.position == boardSize -> gameOver, notify WIN
8. Next player: currentPlayerIndex = (currentPlayerIndex + 1) % players.size()
```

### No Overshoot Rule

```
Player at 98, board size 100, rolls 5:
  98 + 5 = 103 > 100 -> stay at 98.

Player at 98, rolls 2:
  98 + 2 = 100 == boardSize -> WIN!
```

### Chained Entities Example

```
Cell 45 has Ladder to 78.
Cell 78 has Snake to 30.

Player lands on 45 -> climbs to 78 -> bitten to 30. Final position: 30.
```

### Board Setup by Difficulty

```
EasySetup (boardSize=100):
  Snakes:  [25->5, 47->15, 65->52]            -- 3 short snakes
  Ladders: [3->38, 12->50, 28->64, 51->87, 71->92, 80->99]  -- 6 long ladders

MediumSetup (boardSize=100):
  Snakes:  [17->7, 54->34, 62->19, 87->24, 95->75]   -- 5 medium snakes
  Ladders: [3->22, 8->30, 28->76, 58->77, 75->86]    -- 5 medium ladders

HardSetup (boardSize=100):
  Snakes:  [17->2, 35->5, 49->11, 62->19, 78->30, 87->24, 95->56, 99->41]  -- 8 long snakes
  Ladders: [6->14, 23->31, 60->67]  -- 3 short ladders
```

---

## 6. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `Game.lock` | synchronized block | Serializes playTurn |
| `observers` | CopyOnWriteArrayList | Safe iteration during notification |
| `gameOver` | volatile | Visibility across threads |

```
Why Game-level lock?
  Turn-based game. Each turn modifies player position + checks board entities.
  One lock keeps it simple.
```

### Project Structure
```
_25_SnakeAndLadder/
|-- entities/
|   |-- Cell.java
|   |-- Board.java
|   |-- Player.java
|   |-- BoardEntity.java       (abstract: start, end)
|   |-- Snake.java
|   |-- Ladder.java
|   +-- Game.java              (orchestrator)
|-- strategy/
|   |-- DiceStrategy.java      (interface)
|   |-- StandardDice.java
|   |-- BoardSetupStrategy.java (interface)
|   |-- EasySetup.java
|   |-- MediumSetup.java
|   +-- HardSetup.java
|-- enums/
|   |-- Difficulty.java
|   +-- GameEvent.java
|-- observer/
|   |-- GameObserver.java
|   +-- ConsoleObserver.java
|-- Main.java
+-- SnakeAndLadder_Design.md
```
