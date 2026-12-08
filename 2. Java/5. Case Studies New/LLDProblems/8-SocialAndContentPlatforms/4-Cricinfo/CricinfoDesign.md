# CricInfo — Event-Driven Live Cricket Scoring — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Event Processing (The Core)](#6-event-processing-the-core)
- [7. Observer](#7-observer)
- [8. Interaction Flows](#8-interaction-flows)
- [9. PlantUML Class Diagram](#9-plantuml-class-diagram)
- [10. Design Patterns](#10-design-patterns)
- [11. Concurrency](#11-concurrency)
- [12. Quick Reference — Interview Flow](#12-quick-reference--interview-flow)
- [13. Comparison with Previous Systems](#13-comparison-with-previous-systems)

---

## 1. Problem Statement

Design a CricInfo-like system for managing cricket matches with live score updates. The system is event-driven — every ball bowled is a BallEvent, and all state changes (runs, wickets, overs, strike rotation) flow from processing that single event. Observers react to events for live scoreboard and commentary.

---

## 2. Domain Notes

```
CricInfo is an event-driven system. Every ball bowled generates a BallEvent — the atomic unit.
The system doesn't have methods like addRuns() or addWicket(). It has processEvent(BallEvent).
All state changes flow from the event — Command pattern + Event Sourcing.

A Match has two Teams, Innings (first + second), and a MatchStatus.
A Team has Players with roles (BATSMAN, BOWLER, ALL_ROUNDER).
An Innings tracks runs, wickets, overs, and per-player stats (BattingStats, BowlingStats).
  Innings owns a ballLog — the full event history (event sourcing).
  Scorecard is computable from events; we also maintain pre-computed maps for fast access.

BallEvent types:
  NORMAL  — runs scored (0/1/2/3/4/6), legal delivery
  WIDE    — +1 extra, NOT a legal delivery (balls doesn't increment)
  NO_BALL — +1 extra, NOT a legal delivery
  WICKET  — batsman out, legal delivery, dismissal type recorded

Over management:
  6 legal deliveries = 1 over. Wides and no-balls don't count.
  End of over: strike rotates, bowler changes.
  Odd runs during a ball: strike swaps.

Innings ends when: 10 wickets OR overs complete OR target chased (2nd innings).
Match result: won by runs / won by wickets / tied.

Observers react to events:
  ScoreboardObserver — live score display after each ball
  CommentaryObserver — ball-by-ball text commentary
  Fires on: every ball, wickets, over completion, innings end, match end.
```

---

## 3. Requirements

### Functional
1. Create match between two teams with a total overs limit
2. Start innings — set opening pair and bowler
3. Process ball events — single entry point for all state changes
4. Track batting stats per batsman (runs, balls, fours, sixes, strike rate)
5. Track bowling stats per bowler (overs, runs, wickets, economy)
6. Handle WIDE and NO_BALL as illegal deliveries (don't count in over)
7. Auto-rotate strike on odd runs and end of over
8. Auto-detect innings completion (all out / overs done / target chased)
9. Calculate match result
10. Print full scorecard
11. Live score updates via observer

### Non-Functional
1. Event-driven — single processEvent() entry point
2. Event sourcing — ballLog stores full history
3. Observer — decouple display from game logic
4. Extensible — add new ball types, observer types, formats

---

## 4. Core Entities (Top-Down)

```
CricInfoService (orchestrator)
  ├── Map<String, Match> matches
  ├── List<MatchObserver> observers
  │
  ├── Match (id, team1, team2, innings list, status, result)
  │     └── List<Innings>
  │
  ├── Innings (battingTeam, bowlingTeam, state)
  │     ├── runs, wickets, balls (legal deliveries), extras
  │     ├── currentBatsmanId, nonStrikerId, currentBowlerId
  │     ├── List<BallEvent> ballLog (event sourcing)
  │     ├── Map<String, BattingStats> battingCard
  │     └── Map<String, BowlingStats> bowlingCard
  │
  ├── Team (name, List<Player>)
  ├── Player (id, name, role)
  │
  ├── BallEvent (type, runs, batsmanId, bowlerId, dismissalType)
  ├── BattingStats (runs, ballsFaced, fours, sixes, isOut, howOut)
  └── BowlingStats (ballsBowled, runsConceded, wickets, wides, noBalls)
```

---

## 5. Entity Details

### CricInfoService

| Field/Method | Description |
|---|---|
| `createMatch(team1, team2, totalOvers) → Match` | Setup match |
| `startInnings(matchId, battingTeamIdx) → Innings` | Start innings, set opening pair, set target for 2nd |
| `setBowler(matchId, bowlerId)` | Set current bowler (called at start of each over) |
| `processEvent(matchId, BallEvent)` | The single entry point — process ball, update state, notify |
| `printScorecard(matchId, inningsIdx)` | Detailed batting + bowling card |

### Innings

| Field/Method | Description |
|---|---|
| `int runs, wickets, balls, extras` | Score state |
| `int target` | For 2nd innings (0 = first innings) |
| `processEvent(BallEvent)` | Update all state from the event |
| `List<BallEvent> ballLog` | Full event history (event sourcing) |
| `Map<String, BattingStats> battingCard` | Per-batsman stats |
| `Map<String, BowlingStats> bowlingCard` | Per-bowler stats |
| `getOversDisplay() → String` | "4.2" format |
| `getScore() → String` | "IND: 156/3 (18.4 ov)" |

### BallEvent (the command)

| Field/Method | Description |
|---|---|
| `BallType type` | NORMAL, WIDE, NO_BALL, WICKET |
| `int runs` | Runs scored on this ball |
| `String batsmanId, bowlerId` | Who faced, who bowled |
| `DismissalType dismissalType` | Nullable — only for WICKET |

Static factories for clean creation:
```java
BallEvent.normal(4, "kohli", "starc")
BallEvent.wide(0, "rohit", "starc")
BallEvent.noBall(1, "kohli", "cummins")
BallEvent.wicket("smith", "bumrah", DismissalType.BOWLED)
```

### BattingStats

| Field | Description |
|---|---|
| `runs, ballsFaced, fours, sixes` | Batting numbers |
| `isOut, howOut` | Dismissal info |
| `getStrikeRate()` | (runs × 100) / ballsFaced |

### BowlingStats

| Field | Description |
|---|---|
| `ballsBowled, runsConceded, wickets, wides, noBalls` | Bowling figures |
| `getOvers()` | "4.2" format (balls/6 . balls%6) |
| `getEconomy()` | runsConceded / (ballsBowled/6) |

---

## 6. Event Processing (The Core)

```
processEvent(BallEvent):

  NORMAL:
    innings.runs += runs
    batsman: addRuns(runs), addBallFaced(), track fours/sixes
    bowler: addBall(), addRuns(runs)
    balls++ (legal delivery)
    if odd runs → swap strike

  WIDE:
    innings.runs += 1 + extraRuns
    innings.extras += 1 + extraRuns
    bowler: addRuns(1+extra), addWide()
    NOT a legal delivery (balls stays same)

  NO_BALL:
    innings.runs += 1 + extraRuns
    innings.extras += 1 + extraRuns
    bowler: addRuns(1+extra), addNoBall()
    NOT a legal delivery

  WICKET:
    innings.wickets++
    batsman: addBallFaced(), setOut(dismissalType), addRuns(if any)
    bowler: addBall(), addWicket() (unless RUN_OUT)
    balls++ (legal delivery)
    next batsman comes in

  After every ball:
    if balls % 6 == 0 → swap strike (end of over)
    if wickets >= 10 → innings complete (all out)
    if balls >= totalOvers × 6 → innings complete (overs done)
    if 2nd innings && runs >= target → innings complete (chased)
```

---

## 7. Observer

```
MatchObserver (interface)
├── onBallEvent(BallEvent, Innings)     — every ball
├── onWicket(BallEvent, Innings)        — dismissals only
├── onOverComplete(Innings)             — end of over
├── onInningsComplete(Innings)          — innings done
├── onMatchComplete(Match)              — match result

ScoreboardObserver:
  onBallEvent → "[0.3] starc to kohli — 6 run(s) | IND: 12/0 (0.3 ov)"
  onWicket → "❌ rohit BOWLED b starc 5(3)"
  onOverComplete → "--- End of over 1 | IND: 14/1 ---"
  onInningsComplete → "=== INNINGS COMPLETE: IND: 69/3 (5.0 ov) ==="
  onMatchComplete → "🏆 MATCH RESULT: IND won by 3 runs"
```

---

## 8. Interaction Flows

### Setup + First Innings
```
1. Create teams with 11 players each
2. createMatch(team1, team2, totalOvers) → Match
3. startInnings(matchId, 0) → opens with first two batsmen
4. setBowler(matchId, bowlerId) — at start of each over
5. processEvent(matchId, BallEvent.normal(4, "kohli", "starc"))
   → innings updates → observers fire → live score displayed
6. Repeat for each ball
7. When innings completes → auto-detected
```

### Switch Innings
```
8. startInnings(matchId, 1) → target = firstInnings.runs + 1
9. Continue ball-by-ball processing
10. When 2nd innings completes → match result computed
```

### Over Management
```
Every legal delivery → balls++
When balls % 6 == 0:
  - Strike rotates (end of over swap)
  - Caller must setBowler() for next over
Wides and no-balls: balls NOT incremented → over continues
```

### Match Result
```
After 2nd innings:
  if runs >= target → batting team won by (10 - wickets) wickets
  if runs < target  → bowling team won by (target - runs - 1) runs
  if runs == target - 1 → tied
```

---

## 9. PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class CricInfoService {
    - matches : ConcurrentHashMap
    - observers : CopyOnWriteArrayList
    + createMatch(team1, team2, overs) : Match
    + startInnings(matchId, battingIdx) : Innings
    + setBowler(matchId, bowlerId)
    + processEvent(matchId, BallEvent)
    + printScorecard(matchId, inningsIdx)
}

class Match {
    - id : String
    - team1 : Team
    - team2 : Team
    - totalOvers : int
    - inningsList : List<Innings>
    - status : MatchStatus
    - result : String
}

class Innings {
    - battingTeam : Team
    - bowlingTeam : Team
    - runs : int
    - wickets : int
    - balls : int
    - extras : int
    - target : int
    - isComplete : boolean
    - ballLog : List<BallEvent>
    - battingCard : Map<String, BattingStats>
    - bowlingCard : Map<String, BowlingStats>
    + processEvent(BallEvent)
    + getScore() : String
    + getOversDisplay() : String
}

class Team {
    - name : String
    - players : List<Player>
}

class Player {
    - id : String
    - name : String
    - role : PlayerRole
}

class BallEvent {
    - type : BallType
    - runs : int
    - batsmanId : String
    - bowlerId : String
    - dismissalType : DismissalType
    + {static} normal(runs, bat, bowl) : BallEvent
    + {static} wide(runs, bat, bowl) : BallEvent
    + {static} noBall(runs, bat, bowl) : BallEvent
    + {static} wicket(bat, bowl, how) : BallEvent
}

class BattingStats {
    - runs : int
    - ballsFaced : int
    - fours : int
    - sixes : int
    - isOut : boolean
    - howOut : DismissalType
    + getStrikeRate() : double
}

class BowlingStats {
    - ballsBowled : int
    - runsConceded : int
    - wickets : int
    - wides : int
    - noBalls : int
    + getOvers() : String
    + getEconomy() : double
}

interface MatchObserver {
    + onBallEvent(BallEvent, Innings)
    + onWicket(BallEvent, Innings)
    + onOverComplete(Innings)
    + onInningsComplete(Innings)
    + onMatchComplete(Match)
}
class ScoreboardObserver implements MatchObserver

enum BallType {
    NORMAL
    WIDE
    NO_BALL
    WICKET
}

enum DismissalType {
    BOWLED
    CAUGHT
    LBW
    RUN_OUT
    STUMPED
}

enum MatchStatus {
    NOT_STARTED
    IN_PROGRESS
    COMPLETED
}

enum PlayerRole {
    BATSMAN
    BOWLER
    ALL_ROUNDER
}

CricInfoService --> Match : manages
CricInfoService --> MatchObserver : notifies
Match --> Team : has two
Match --> Innings : has list
Innings --> BallEvent : logs (event sourcing)
Innings --> BattingStats : per batsman
Innings --> BowlingStats : per bowler
Team --> Player : has 11

@enduml
```

---

## 10. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Command** | BallEvent — each ball is a command describing what happened | Single processing method, decoupled creation from handling |
| **Event Sourcing** | ballLog stores all BallEvents — full match history | Replay, audit, scorecard computable from events |
| **Observer** | MatchObserver — scoreboard/commentary react to events | Decouple display from game logic |
| **Factory Method** | BallEvent.normal(), .wide(), .wicket() — static factories | Clean event creation |

---

## 11. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `Innings.ballLog` | CopyOnWriteArrayList | Append-only, observers read during iteration |
| `battingCard, bowlingCard` | LinkedHashMap (insertion-ordered) | Single-match sequential, but ordered for scorecard display |
| `matches` | ConcurrentHashMap | Multiple matches in parallel |
| `observers` | CopyOnWriteArrayList | Safe notification |

A single match is processed sequentially (one ball at a time — cricket is inherently sequential).
Concurrency matters across different matches running in parallel, not within a single match.

### Event Sourcing Benefit
```
The ballLog is the source of truth.
If you replay all events from ballLog, you reconstruct the exact match state.
Scorecard = f(ballLog). No separate state to corrupt.
```

---

## 12. Quick Reference — Interview Flow

```
1. "CricInfo: teams, players, match, innings, live score — event-driven"
2. Entities: Match, Team, Player, Innings, BallEvent, BattingStats, BowlingStats
3. BallEvent is the atomic unit — NORMAL/WIDE/NO_BALL/WICKET + runs + players
4. Single entry point: processEvent(matchId, BallEvent) — all state flows from events
5. Event processing: update innings → batsman stats → bowler stats → check over/innings end
6. Over: 6 legal balls, wides/no-balls don't count, strike rotates at end
7. Innings end: 10 wickets / overs done / target chased
8. Observer: ScoreboardObserver (live score after each ball)
9. Event sourcing: ballLog stores full history, scorecard computable from events
10. Static factories: BallEvent.normal(4, "kohli", "starc")
```

---

## 13. Comparison with Previous Systems

| Concept | Source | CricInfo |
|---------|--------|----------|
| Observer | All systems | MatchObserver — multi-method (ball, wicket, over, innings, match) |
| State machine | Food Delivery, Ride Hailing | MatchStatus (NOT_STARTED → IN_PROGRESS → COMPLETED) |
| Event-driven | Restaurant (kitchen queue → observer) | processEvent — single entry point, all state flows from BallEvent |
| Event sourcing | New | ballLog — full history, replayable, scorecard = f(events) |
| Command pattern | New | BallEvent = command describing what happened |
| Factory method | New | BallEvent.normal(), .wide(), .wicket() — clean creation |
| Analytics (Spotify) | Spotify PlayRecord | BallEvent = PlayRecord equivalent (atomic unit of data) |

### New Concepts
1. Event-driven architecture — single processEvent entry point
2. Event sourcing — ballLog as source of truth
3. Multi-method observer — different callbacks for different event types
4. Over management — legal vs illegal deliveries, strike rotation
5. Static factory methods on BallEvent

### Project Structure
```
_13_CricInfo/
├── entities/
│   ├── CricInfoService.java   (createMatch, startInnings, processEvent, printScorecard)
│   ├── Match.java             (teams, innings, status, result)
│   ├── Innings.java           (core: processEvent, ballLog, batting/bowling cards)
│   ├── BallEvent.java         (atomic unit + static factories)
│   ├── Team.java              (name, 11 players)
│   ├── Player.java            (id, name, role)
│   ├── BattingStats.java      (runs, balls, fours, sixes, strikeRate)
│   └── BowlingStats.java      (overs, runs, wickets, economy)
├── observer/
│   ├── MatchObserver.java     (5 callback methods)
│   └── ScoreboardObserver.java (live score display)
├── enums/
│   ├── BallType.java          (NORMAL, WIDE, NO_BALL, WICKET)
│   ├── DismissalType.java     (BOWLED, CAUGHT, LBW, RUN_OUT, STUMPED)
│   ├── MatchStatus.java       (NOT_STARTED, IN_PROGRESS, COMPLETED)
│   └── PlayerRole.java        (BATSMAN, BOWLER, ALL_ROUNDER)
├── Main.java
└── CricInfo_Design.md
```
