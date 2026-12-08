# Traffic Control System -- LLD

## What V3 Adds Over V1/V2

```
V1: Basic pair-based cycle with configurable timing + observer monitoring.
V2: + Emergency vehicle override with safe transitions.
V3: + SignalPhase/SignalPlan replaces the hardcoded pair toggle.
    Supports any intersection shape (4-way, T-intersection, 5-way).
    Emergency override still works -- same logic, applied on top of the plan.
```

---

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
An Intersection owns 4 TrafficLights and a SignalPlan.
  It runs a cycle loop on a dedicated daemon thread.
  At any moment, the lights match the current SignalPhase.

A SignalPlan is an ordered list of SignalPhases to cycle through.
  Different intersections can have different plans:
    - Standard 4-way: NS_GREEN -> NS_YELLOW -> EW_GREEN -> EW_YELLOW
    - T-intersection: NS_GREEN -> NS_YELLOW -> E_ONLY_GREEN -> E_ONLY_YELLOW
    - Configurable durations per phase.

A SignalPhase defines what ALL directions should be simultaneously.
  It maps each Direction to a SignalState + holds the duration.
  Safety validation at construction: at most one axis can be non-RED.

A TrafficLight is a simple display -- direction + current SignalState.
  It does NOT decide when to change. The Intersection decides.

Evolution from V1/V2:
  V1: boolean northSouthActive toggle, SignalTimingConfig.
  V2: + emergencyOverride, inEmergency flag.
  V3: boolean toggle replaced by SignalPlan. The cycle loop iterates the plan:
      while (running && !inEmergency) {
          applyPhase(plan.getPhase(currentPhaseIndex));
          sleep(phase.getDurationMs());
          currentPhaseIndex = (currentPhaseIndex + 1) % plan.size();
      }
  Emergency override is unchanged from V2.

Why NOT State Pattern?
  Traffic light states are display values, not behaviors.
  A light can't decide when to transition -- only the Intersection knows.
  SignalState is an enum. SignalPlan drives the cycle. Simpler and safer.

Thread model:
  One daemon thread per intersection, per-intersection lock, independent.
```

---

## 2. Requirements

### Functional
1. Handle multiple intersections, each operating independently
2. Control signals for all 4 directions at a single intersection
3. Configurable timing intervals via SignalPhase/SignalPlan
4. Automatically cycle through signal phases in order
5. Notify a central monitor on every state change
6. Emergency override: give GREEN to a specific direction safely
7. Resume normal cycle after emergency is cleared
8. **[V3] Support any intersection shape (4-way, T-intersection, etc.)**

### Non-Functional
1. Safety -- SignalPhase validates no conflicting axes at construction
2. Yellow is NEVER skipped
3. Thread-safe -- per-intersection lock
4. Extensible -- new intersection shapes = new SignalPlan, zero code changes

---

## 3. Core Entities (Top-Down)

```
TrafficControlSystem (registry)
  |
  +-- Intersection (orchestrator)
        |-- Map<Direction, TrafficLight> lights
        |-- SignalPlan plan
        |   +-- List<SignalPhase> phases
        |       +-- SignalPhase (direction->state map + durationMs)
        |-- Thread cycleThread (daemon)
        |-- Object lock (per-intersection)
        +-- CopyOnWriteArrayList<TrafficObserver> observers

Enums: Direction (NORTH, SOUTH, EAST, WEST), SignalState (GREEN, YELLOW, RED)
Observer: TrafficObserver (interface) -> CentralMonitor (concrete)
```

---

## 4. Entity Details

### SignalPhase

| Field/Method | Description |
|---|---|
| `String name` | Phase name (e.g., "NS_GREEN", "E_ONLY_GREEN") |
| `EnumMap<Direction, SignalState> directionStates` | What state each direction should be in |
| `long durationMs` | How long this phase lasts |
| `getState(direction)` | Returns the SignalState for a direction (defaults to RED) |
| `validate()` | Checks at construction: at most one axis non-RED |

```
Example phases for a T-intersection (no WEST traffic):

  NS_GREEN:       NORTH=GREEN, SOUTH=GREEN, EAST=RED, WEST=RED     (4000ms)
  NS_YELLOW:      NORTH=YELLOW, SOUTH=YELLOW, EAST=RED, WEST=RED   (1500ms)
  E_ONLY_GREEN:   NORTH=RED, SOUTH=RED, EAST=GREEN, WEST=RED       (3000ms)
  E_ONLY_YELLOW:  NORTH=RED, SOUTH=RED, EAST=YELLOW, WEST=RED      (1500ms)

WEST is always RED. This is impossible with the V1 pair toggle (which always
sets E/W together). With SignalPhase, any combination is expressible.
```

### SignalPlan

| Field/Method | Description |
|---|---|
| `List<SignalPhase> phases` | Immutable ordered list of phases |
| `getPhase(index)` | Get phase at index |
| `size()` | Number of phases |
| `standard4Way(greenMs, yellowMs)` | Factory for standard 4-way plan |

### Intersection

| Field/Method | Description |
|---|---|
| `String id` | Unique identifier |
| `Map<Direction, TrafficLight> lights` | One light per direction |
| `SignalPlan plan` | The phase cycle configuration |
| `int currentPhaseIndex` | Which phase is currently active |
| `volatile boolean running` | Shutdown flag |
| `volatile boolean inEmergency` | Emergency flag -- cycle exits when set |
| `Object lock` | Per-intersection lock |
| `start()` / `stop()` | Launch / stop the cycle thread |
| `emergencyOverride(direction)` | GREEN lights -> YELLOW -> RED, then direction -> GREEN |
| `clearEmergency()` | Resume normal cycle from phase 0 |
| `applyPhase(phase)` | Set all 4 lights to match the phase definition (lock-protected) |

### TrafficLight, TrafficControlSystem, TrafficObserver, CentralMonitor

Same as V1/V2. No changes.

---

## 5. Interaction Flows

### V3 Cycle Loop

```
runCycle():
  1. applyPhase(plan.getPhase(0))             -- set initial phase
  2. while (running && !inEmergency):
       sleep(currentPhase.durationMs)          -- hold current phase
       currentPhaseIndex = (index + 1) % size  -- advance (circular)
       applyPhase(plan.getPhase(index))        -- apply next phase atomically

applyPhase(phase):
  synchronized (lock):
    for each Direction d:
      setLightState(d, phase.getState(d))      -- only fires event if state changed
```

### V1 vs V3 Cycle Comparison

```
V1 (pair toggle):                        V3 (plan-driven):
  boolean northSouthActive = true          int currentPhaseIndex = 0
  while (running) {                        while (running) {
    activeA/B = toggle ? NS : EW               phase = plan.getPhase(index)
    sleep(greenMs)                              applyPhase(phase)      // sets all 4 lights
    setPair(active, YELLOW)                     sleep(phase.durationMs)
    sleep(yellowMs)                             index = (index + 1) % plan.size()
    setPair(active, RED)                   }
    setPair(waiting, GREEN)
    toggle = !toggle
  }

V1: 2 possible states (NS active or EW active), hardcoded logic.
V3: N possible phases, driven by configuration.
```

### Full Cycle Visual (standard 4-way)

```
Time    NORTH    SOUTH    EAST     WEST     Phase
-----   ------   ------   ------   ------   ------
0s      GREEN    GREEN    RED      RED      NS_GREEN (5s)
5s      YELLOW   YELLOW   RED      RED      NS_YELLOW (2s)
7s      RED      RED      GREEN    GREEN    EW_GREEN (5s)
12s     RED      RED      YELLOW   YELLOW   EW_YELLOW (2s)
14s     GREEN    GREEN    RED      RED      NS_GREEN -- repeats
```

### Full Cycle Visual (T-intersection)

```
Time    NORTH    SOUTH    EAST     WEST     Phase
-----   ------   ------   ------   ------   ------
0s      GREEN    GREEN    RED      RED      NS_GREEN (4s)
4s      YELLOW   YELLOW   RED      RED      NS_YELLOW (1.5s)
5.5s    RED      RED      GREEN    RED      E_ONLY_GREEN (3s)
8.5s    RED      RED      YELLOW   RED      E_ONLY_YELLOW (1.5s)
10s     GREEN    GREEN    RED      RED      NS_GREEN -- repeats

WEST is ALWAYS RED. This is impossible with V1's pair toggle.
```

### Emergency Override (same as V2)

```
emergencyOverride(EAST):
  1. inEmergency = true (cycle loop exits)
  2. GREEN lights -> YELLOW
  3. sleep(yellowMs)
  4. All non-RED -> RED
  5. EAST -> GREEN

clearEmergency():
  1. inEmergency = false
  2. Restart cycle from phase 0
```

---

## 6. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Observer** | TrafficObserver / CentralMonitor | Decoupled monitoring |
| **Strategy (configuration)** | SignalPlan / SignalPhase | Different intersections use different plans. The cycle logic is the same; only the plan varies. |
| **Factory Method** | `SignalPlan.standard4Way()`, `SignalPhase.nsGreen()` etc. | Convenience for common configurations |
| **Composition** | Intersection owns lights + plan | Single responsibility per class |

### Why NOT State Pattern?

```
Traffic light states are display values, not behaviors.
A light can't decide when to transition -- it doesn't know the other lights.
Only the Intersection + SignalPlan knows the full picture.
SignalState is an enum. SignalPlan drives transitions.
```

---

## 7. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `Intersection.lock` | `synchronized` | Atomic phase application |
| `running` | `volatile boolean` | Shutdown flag |
| `inEmergency` | `volatile boolean` | Emergency flag |
| `TrafficControlSystem.intersections` | `ConcurrentHashMap` | Thread-safe registry |
| `observers` | `CopyOnWriteArrayList` | Safe iteration |

### Project Structure
```
trafficcontrolsystem/
|-- config/
|   |-- SignalPhase.java                 (direction->state map + duration + validation)
|   +-- SignalPlan.java                  (ordered list of phases + standard4Way factory)
|-- entities/
|   |-- TrafficLight.java                (direction + current state)
|   |-- Intersection.java               (plan-driven cycle + emergency override)
|   +-- TrafficControlSystem.java        (registry + bulk start/stop)
|-- enums/
|   |-- Direction.java                   (NORTH, SOUTH, EAST, WEST)
|   +-- SignalState.java                 (GREEN, YELLOW, RED)
|-- observer/
|   |-- TrafficObserver.java             (interface)
|   +-- CentralMonitor.java             (concrete: logs changes)
|-- Main.java                            (demos: 4-way + T-intersection + emergency)
+-- TrafficControlSystem_Design.md
```
