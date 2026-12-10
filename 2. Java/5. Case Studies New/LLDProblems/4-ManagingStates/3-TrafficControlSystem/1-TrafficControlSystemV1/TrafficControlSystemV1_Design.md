# Traffic Control System -- LLD

## Table of Contents
- [1. Domain Notes](#1-domain-notes)
- [2. Requirements](#2-requirements)
- [3. Core Entities (Top-Down)](#3-core-entities-top-down)
- [4. Entity Details](#4-entity-details)
- [5. Interaction Flows](#5-interaction-flows)
- [6. Design Patterns](#6-design-patterns)
- [7. Concurrency](#7-concurrency)

---

## 1. Domain Notes

```
A TrafficControlSystem is the central registry for all intersections.
An Intersection owns 4 TrafficLights (NORTH, SOUTH, EAST, WEST) and a SignalTimingConfig.
  It runs a cycle loop on a dedicated daemon thread.
  At any moment, one pair (N/S or E/W) is GREEN while the other is RED.

A TrafficLight is a simple display — direction + current SignalState.
  It does NOT decide when to change. The Intersection decides and calls setState().
  This guarantees the safety invariant: only the Intersection controls who is green.

A SignalTimingConfig holds green and yellow durations.
  Red duration is COMPUTED (= opposing pair's green + yellow).
  By deriving it, we make inconsistent timings impossible. Safety by construction.

The cycle for a standard 4-way intersection:
  Phase 1: N/S = GREEN,  E/W = RED       (hold for greenDurationMs)
  Phase 2: N/S = YELLOW, E/W = RED       (hold for yellowDurationMs)
  Phase 3: N/S = RED,    E/W = GREEN     (hold for greenDurationMs)
  Phase 4: N/S = RED,    E/W = YELLOW    (hold for yellowDurationMs)
  Then back to Phase 1.

Safety invariant:
  At any moment, at most ONE axis (NS or EW) can be GREEN or YELLOW.
  The other axis MUST be RED.
  Enforced by the structure of the cycle loop -- all transitions happen
  sequentially on a single thread, so no conflicting greens are possible.

Observer: TrafficObserver.onSignalChanged() for monitoring.
  CentralMonitor is a concrete observer that logs every change.

Why NOT State Pattern?
  Traffic light states don't have different behaviors — they're displays.
  The cycle is driven externally by the Intersection, not by the light itself.
  A light CAN'T decide when to transition because it doesn't know what
  the OTHER lights are doing. Only the Intersection knows the full picture.
  SignalState is an enum. The pair-based cycle drives transitions. Simpler and safer.

Thread model:
  Each Intersection runs its own cycle on its own daemon thread.
  Intersections are fully independent — no shared mutable state between them.
  V1 has NO lock -- only one thread (the cycle thread) modifies lights.
  V2 adds emergencyOverride() from an external thread, requiring a lock.

Interview approach:
  1. Clarify requirements
  2. Define enums (Direction, SignalState)
  3. Model TrafficLight — simple holder, defaults to RED
  4. Extract SignalTimingConfig — configurable, computed RED duration
  5. Add Observer pattern — ITrafficObserver + CentralMonitor
  6. Build Intersection — pair-based cycle loop, single-thread phase apply
  7. Add TrafficControlSystem — registry + bulk start/stop
```

---

## 2. Requirements

### Functional
1. Handle multiple intersections, each operating independently
2. Control signals for all 4 directions (NORTH, SOUTH, EAST, WEST) at a single intersection
3. Support configurable timing intervals for green and yellow phases (red is derived)
4. Automatically cycle through signal phases in the correct order
5. Notify a central monitor when any traffic light state changes

### Non-Functional
1. Modularity — clearly separated components
2. Extensible — easy to add new features (emergency override, adaptive timing)
3. Real-time — timing precise to the second
4. Safety — conflicting signals must never be active simultaneously
5. Safety — conflicting signals must never be active simultaneously (single-thread guarantee)

---

## 3. Core Entities (Top-Down)

```
TrafficControlSystem (registry — manages all intersections)
  |-- ConcurrentHashMap<String, Intersection> intersections
  |
  +-- Intersection (orchestrator — owns 4 lights, runs the cycle)
        |-- Map<Direction, TrafficLight> lights
        |-- SignalTimingConfig config
        |-- Thread cycleThread (daemon — runs the cycle loop)
        |-- volatile boolean running (shutdown flag)
        |-- CopyOnWriteArrayList<TrafficObserver> observers
        |
        +-- TrafficLight (simple display — direction + current state)
              |-- Direction direction
              +-- SignalState currentState

Enums: Direction (NORTH, SOUTH, EAST, WEST), SignalState (GREEN, YELLOW, RED)
Observer: TrafficObserver (interface) -> CentralMonitor (concrete: logs changes)
```

---

## 4. Entity Details

### TrafficControlSystem

| Field/Method | Description |
|---|---|
| `ConcurrentHashMap<String, Intersection> intersections` | Thread-safe registry of all managed intersections |
| `registerIntersection(id, config)` | Create and register an intersection |
| `addObserverToAll(observer)` | Wire up a global observer to every intersection |
| `startAll()` | Start the cycle thread for every intersection |
| `stopAll()` | Stop all intersection cycle threads gracefully |

### Intersection

| Field/Method | Description |
|---|---|
| `String id` | Unique intersection identifier |
| `Map<Direction, TrafficLight> lights` | One light per direction, all start RED |
| `SignalTimingConfig config` | Green and yellow durations |
| `boolean northSouthActive` | Which pair is currently green |
| `volatile boolean running` | Shutdown flag |
| `Thread cycleThread` | Daemon thread running the cycle loop |

| `CopyOnWriteArrayList<TrafficObserver> observers` | Registered observers |
| `start()` | Launch the cycle thread |
| `stop()` | Set running=false, interrupt, join |
| `getCurrentStates()` | Snapshot of all 4 light states |

### TrafficLight

| Field/Method | Description |
|---|---|
| `Direction direction` | Which direction this light controls |
| `SignalState currentState` | Current signal (GREEN, YELLOW, RED). Defaults to RED. |
| `setState(state)` | Called ONLY by Intersection — never by external code |

### SignalTimingConfig

| Field/Method | Description |
|---|---|
| `long greenDurationMs` | How long the green phase lasts |
| `long yellowDurationMs` | How long the yellow phase lasts |
| `getRedDurationMs()` | COMPUTED: greenDurationMs + yellowDurationMs |
| `ofSeconds(green, yellow)` | Convenience factory |

```
Red is derived, not stored:
  When N/S is green for 5s and yellow for 2s, E/W is red for exactly 7s.
  By computing it, we make it impossible for timings to be inconsistent.
```

### TrafficObserver (interface)

| Method | Description |
|---|---|
| `onSignalChanged(intersectionId, direction, oldState, newState)` | Called on every light state change |

### CentralMonitor

| Field/Method | Description |
|---|---|
| `Object consoleLock` | Prevents interleaved output from multiple intersection threads |
| `onSignalChanged(...)` | Prints: `[Monitor] Main-St | NORTH: RED -> GREEN` |

### Enums

```
Direction:   NORTH, SOUTH, EAST, WEST
SignalState:  GREEN, YELLOW, RED
```

---

## 5. Interaction Flows

### System Startup

```
1. Create TrafficControlSystem
2. Register intersections with different SignalTimingConfigs
3. Wire up CentralMonitor as observer to all intersections
4. system.startAll() -> each intersection's cycle thread starts
```

### Cycle Loop (one iteration)

```
State: N/S is GREEN, E/W is RED. northSouthActive = true.

1. sleep(greenDurationMs)                              -- hold GREEN
2. N/S -> YELLOW                                       -- notify observers
3. sleep(yellowDurationMs)                             -- hold YELLOW
4. N/S -> RED                                          -- notify observers
   E/W -> GREEN                                        -- notify observers
5. northSouthActive = !northSouthActive                -- swap active pair
6. Back to step 1 (now E/W is active)

No lock needed: only the cycle thread modifies lights.
All transitions happen sequentially on this one thread.
V2 adds synchronized blocks when emergencyOverride() introduces a second thread.
```

### Full Cycle Visual

```
Time    NORTH    SOUTH    EAST     WEST     Phase
-----   ------   ------   ------   ------   ------
0s      GREEN    GREEN    RED      RED      NS_GREEN (5s)
5s      YELLOW   YELLOW   RED      RED      NS_YELLOW (2s)
7s      RED      RED      GREEN    GREEN    EW_GREEN (5s)
12s     RED      RED      YELLOW   YELLOW   EW_YELLOW (2s)
14s     GREEN    GREEN    RED      RED      NS_GREEN -- cycle repeats
```

### Graceful Shutdown

```
1. system.stopAll()
2. For each intersection:
   a. running = false
   b. cycleThread.interrupt() -- unblocks sleep
   c. cycleThread.join(10s) -- wait for clean exit
3. All lights remain in their last state
```

---

## 6. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Observer** | TrafficObserver / CentralMonitor | Decouple signal changes from monitoring. New monitor = new class + subscribe(). |
| **Composition** | Intersection owns 4 TrafficLights + SignalTimingConfig | Single responsibility per class |
| **Facade** | TrafficControlSystem | Hides intersection management complexity from the caller |

### Why NOT State Pattern?

```
In ATM/VendingMachine, states have DIFFERENT BEHAVIORS:
  IdleState.insertCard() -> transitions to CardInsertedState
  Each state handles different actions differently.

In Traffic Control, states are just DISPLAY VALUES:
  GREEN doesn't "do" anything different than RED.
  The light doesn't decide when to change — the controller does.
  A light CAN'T make the transition decision because it doesn't know
  what the OTHER lights are doing. Only the Intersection knows.

Therefore: SignalState is an enum. Pair-based cycle drives transitions.
```

---

## 7. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `Intersection.running` | `volatile boolean` | Shutdown flag visible across threads |
| `TrafficControlSystem.intersections` | `ConcurrentHashMap` | Thread-safe registry |
| `observers` | `CopyOnWriteArrayList` | Safe iteration during notification |
| `CentralMonitor.consoleLock` | `synchronized` | Prevent interleaved output |

```
Why no lock in V1?
  In V1, only one thread (the cycle thread) ever modifies lights.
  No external thread calls setLightState, so there's no contention.
  The safety invariant (at most one axis non-RED) is guaranteed by the
  sequential structure of the cycle loop -- not by a lock.
  V2 adds emergencyOverride() from an external thread -- that's when
  a per-intersection lock becomes necessary.

  Per-light locks can't enforce "at most one axis non-RED."
  One lock per intersection (V2) is simpler and correct.

Why no cross-intersection locking?
  Intersections are independent. No shared mutable state.
```

### Project Structure
```
trafficcontrolsystem/
|-- entities/
|   |-- TrafficLight.java                (direction + current state)
|   |-- SignalTimingConfig.java          (configurable green/yellow, computed red)
|   |-- Intersection.java               (4 lights + cycle thread + single-thread phase apply)
|   +-- TrafficControlSystem.java        (registry + bulk start/stop)
|-- enums/
|   |-- Direction.java                   (NORTH, SOUTH, EAST, WEST)
|   +-- SignalState.java                 (GREEN, YELLOW, RED)
|-- observer/
|   |-- TrafficObserver.java             (interface)
|   +-- CentralMonitor.java             (concrete: logs changes)
|-- Main.java
+-- TrafficControlSystem_Design.md
```
