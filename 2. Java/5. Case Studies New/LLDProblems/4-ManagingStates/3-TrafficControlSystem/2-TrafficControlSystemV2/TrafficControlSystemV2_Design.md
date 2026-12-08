# Traffic Control System V2 -- LLD

## What V2 Adds Over V1

```
V1: Basic pair-based cycle with configurable timing + observer monitoring.
V2: + Emergency vehicle override with safe transitions.

New in V2:
  - emergencyOverride(Direction): safely transition all greens -> yellow -> red,
    then give GREEN to the emergency direction only.
  - clearEmergency(): resume normal cycle from scratch.
  - volatile boolean inEmergency: cycle loop checks this and exits when set.

Safety during emergency:
  We NEVER skip yellow. Even in an emergency, currently-green lights go
  YELLOW -> RED before the emergency direction gets GREEN.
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
Everything from V1 applies, plus:

Emergency override:
  An emergency vehicle approaches from a direction (e.g., EAST).
  If EAST is already GREEN -> do nothing.
  If EAST is RED:
    1. Set inEmergency = true (cycle loop exits on next check)
    2. Any GREEN lights -> YELLOW (safe transition)
    3. sleep(yellowDurationMs) -- hold yellow
    4. All non-RED lights -> RED
    5. Emergency direction -> GREEN
    6. Hold until clearEmergency() is called

clearEmergency():
  1. Set inEmergency = false
  2. Interrupt old cycle thread
  3. Start a new cycle thread (restarts from N/S GREEN)

The cycle loop checks `inEmergency` at every phase boundary:
  while (running && !inEmergency) { ... }
  When inEmergency becomes true, the loop exits cleanly.
  The emergency override method then takes control of the lights.
```

---

## 2. Requirements

### Functional (V1 + V2)
1. Handle multiple intersections, each operating independently
2. Control signals for all 4 directions at a single intersection
3. Configurable timing intervals for green and yellow phases
4. Automatically cycle through signal phases
5. Notify a central monitor when any light changes
6. **[V2] Emergency override: give GREEN to a specific direction safely**
7. **[V2] Resume normal cycle after emergency is cleared**

### Non-Functional
1. Safety -- conflicting signals never active, even during emergency
2. Yellow is NEVER skipped -- even in emergency transitions
3. Thread-safe -- per-intersection lock
4. Clean shutdown via volatile flag + interrupt

---

## 3. Core Entities (Top-Down)

```
Same as V1, with Intersection gaining:
  - volatile boolean inEmergency
  - emergencyOverride(Direction)
  - clearEmergency()
  - startCycleThread() (extracted for restarting after emergency)

TrafficControlSystem -> Intersection -> TrafficLight
                                     -> SignalTimingConfig
                     -> TrafficObserver -> CentralMonitor
```

---

## 4. Entity Details

### Intersection (V2 additions)

| Field/Method | Description |
|---|---|
| `volatile boolean inEmergency` | Emergency flag -- cycle loop exits when set |
| `emergencyOverride(direction)` | GREEN lights -> YELLOW -> RED, then emergency direction -> GREEN |
| `clearEmergency()` | Resume normal cycle -- restart cycle thread |
| `startCycleThread()` | Extracted helper -- creates and starts the daemon cycle thread |

All V1 fields and methods are unchanged.

### Emergency Override Flow

```
emergencyOverride(Direction.EAST):

  synchronized (lock):
    1. Check: is EAST already GREEN? -> do nothing
    2. Set inEmergency = true
    3. All GREEN lights -> YELLOW (notify observers)

  sleep(yellowDurationMs)   // hold yellow, outside lock

  synchronized (lock):
    4. All non-RED lights -> RED (notify observers)
    5. EAST -> GREEN (notify observers)
```

### clearEmergency Flow

```
clearEmergency():
  synchronized (lock):
    1. inEmergency = false
    2. Interrupt old cycle thread, join
    3. startCycleThread() -> new thread starts runCycle()
       -> N/S = GREEN, E/W = RED, resume normal cycling
```

---

## 5. Interaction Flows

### Emergency Override Scenario

```
Time  Event
----  -----
0s    System starts. N/S = GREEN, E/W = RED.
3s    AMBULANCE approaching from EAST.
      emergencyOverride(EAST):
        N/S: GREEN -> YELLOW   (notify: NORTH YELLOW, SOUTH YELLOW)
        sleep(2s)              (yellow duration)
        N/S: YELLOW -> RED     (notify: NORTH RED, SOUTH RED)
        EAST: RED -> GREEN     (notify: EAST GREEN)
      "EAST is now GREEN for emergency vehicle."
8s    clearEmergency():
        Resume normal cycle.
        N/S: (cycle thread restarts) RED -> GREEN
        EAST: GREEN -> RED
      Normal cycling continues...
```

### Visual: Emergency Interrupting the Cycle

```
Time   NORTH   SOUTH   EAST    WEST     What's happening
-----  ------  ------  ------  ------   ----------------
0s     GREEN   GREEN   RED     RED      Normal: NS_GREEN
3s     YELLOW  YELLOW  RED     RED      Emergency: safe transition
5s     RED     RED     GREEN   RED      Emergency: EAST gets GREEN
                                         (only EAST, not WEST -- single direction)
10s    GREEN   GREEN   RED     RED      clearEmergency -> normal cycle resumes
```

### V1 Flows Still Apply

All the V1 flows (startup, normal cycle, shutdown) are unchanged.

---

## 6. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Observer** | TrafficObserver / CentralMonitor | Same as V1 -- decoupled monitoring |
| **Composition** | Intersection owns 4 TrafficLights + Config | Same as V1 |
| **Facade** | TrafficControlSystem | Same as V1 |

No new patterns in V2 -- the emergency feature is added to the existing Intersection class.
It's a natural extension, not a redesign.

---

## 7. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `Intersection.lock` | `synchronized` | Atomic phase transitions (normal AND emergency) |
| `inEmergency` | `volatile boolean` | Cycle loop sees it immediately when set by emergencyOverride |
| `running` | `volatile boolean` | Shutdown flag |
| `emergencyOverride` | Acquires lock, sets lights, releases, sleeps, re-acquires | Yellow hold is outside lock -- doesn't block cycle thread's lock acquisition during exit |

```
Thread interaction during emergency:
  Cycle thread: running and holding GREEN.
    -> emergencyOverride(EAST) is called on a different thread.
    -> Sets inEmergency = true.
    -> Cycle thread sees inEmergency at next check, exits loop.
    -> Emergency thread acquires lock, transitions lights.
    -> clearEmergency() starts a new cycle thread.

The yellow sleep in emergencyOverride is OUTSIDE the lock:
  This is intentional. If we held the lock during the 2-second yellow wait,
  the cycle thread couldn't acquire the lock to check inEmergency and exit.
  By releasing the lock, the cycle thread can exit cleanly while we're waiting.
```

### Project Structure
```
trafficcontrolsystem/
|-- entities/
|   |-- TrafficLight.java                (direction + current state) [same as V1]
|   |-- SignalTimingConfig.java          (configurable timing) [same as V1]
|   |-- Intersection.java               (V1 + emergencyOverride + clearEmergency)
|   +-- TrafficControlSystem.java        (registry) [same as V1]
|-- enums/
|   |-- Direction.java                   [same as V1]
|   +-- SignalState.java                 [same as V1]
|-- observer/
|   |-- TrafficObserver.java             [same as V1]
|   +-- CentralMonitor.java             [same as V1]
|-- Main.java                            (V2 demo: normal + emergency + resume)
+-- TrafficControlSystemV2_Design.md
```
