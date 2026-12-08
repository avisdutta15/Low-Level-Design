# Task Scheduler — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Interaction Flows](#6-interaction-flows)
- [7. PlantUML Class Diagram](#7-plantuml-class-diagram)
- [8. Design Patterns](#8-design-patterns)
- [9. Concurrency](#9-concurrency)
- [10. Quick Reference — Interview Flow](#10-quick-reference--interview-flow)
- [11. Comparison with Previous Systems](#11-comparison-with-previous-systems)

---

## 1. Problem Statement

Design a multi-threaded task scheduler with DAG dependency resolution (Kahn's algorithm), CAS-based status transitions, recurring tasks, failure propagation, cancellation, and graceful shutdown — using a worker thread pool that consumes from a blocking queue.

---

## 2. Domain Notes

```
A Scheduler manages ScheduledTasks that may depend on each other (DAG).
A ScheduledTask has an action (Runnable), optional scheduled time, optional recurrence interval,
  and optional parent task IDs (dependencies).
Tasks form a Directed Acyclic Graph — a task only runs when all its parents have completed.

Kahn's Algorithm resolves dependency order:
  Each task has an in-degree = number of incomplete parents.
  When a parent completes → atomically decrement children's in-degree.
  When in-degree hits 0 and scheduled time has arrived → task is ready to enqueue.
  Diamond DAG: A → B, A → C, B+C → D. B and C run in parallel after A. D waits for both.

Architecture — two types of threads:
  Scheduler Loop (1 thread):
    Polls every 100ms.
    Finds PENDING tasks with in-degree 0 and scheduled time arrived.
    CAS transitions PENDING → ENQUEUED, puts task in queue.

  Worker Pool (N threads):
    Block on LinkedBlockingQueue.take() — no busy-wait, no polling.
    Pull task, CAS ENQUEUED → RUNNING, execute.
    On success: RUNNING → COMPLETED, unlock children (Kahn's step).
    On failure: RUNNING → FAILED, BFS-propagate failure to all transitive dependents.
    On recurring completion: re-register with new scheduled time = now + interval.

Status transitions use CAS (AtomicInteger.compareAndSet):
  PENDING → ENQUEUED    (scheduler loop or onCompleted)
  ENQUEUED → RUNNING    (worker thread)
  RUNNING → COMPLETED   (worker — success)
  RUNNING → FAILED      (worker — exception)
  PENDING → CANCELLED   (cancelTask)
  ENQUEUED → CANCELLED  (cancelTask)
  PENDING → FAILED      (failure propagation)
  ENQUEUED → FAILED     (failure propagation)
  Only ONE thread wins any given transition — no locks needed for status.

Failure propagation: BFS from failed task through DAG edges.
  Each child is CAS-transitioned to FAILED. Each task only failed once.
  "Dependency failed" exception attached.

Cancellation: CAS PENDING/ENQUEUED → CANCELLED + set volatile cancelled flag.
  Propagate failure to all dependents (they can't run without parent).

Recurring tasks: after completion, re-register with new ID and scheduledTimeMs = now + intervalMs.
  Scheduler loop picks it up when time arrives.

Graceful shutdown: close queue → set shutdown flag → interrupt workers → join.

Observer pattern: TaskObserver.onEvent(TaskEvent) for STARTED/COMPLETED/FAILED/CANCELLED.
  CopyOnWriteArrayList for thread-safe observer iteration.
```

---

## 3. Requirements

### Functional
1. Schedule tasks with optional dependencies (DAG)
2. Schedule tasks for a future time
3. Schedule recurring tasks at fixed intervals
4. Execute tasks in dependency order — parallel where possible
5. Propagate failure to all transitive dependents (BFS)
6. Cancel pending/enqueued tasks — propagate to dependents
7. Notify observers on task lifecycle events
8. Graceful shutdown — drain queue, stop workers

### Non-Functional
1. Thread-safe — CAS status transitions, no double-execution
2. Lock-free where possible (AtomicInteger for status + in-degree)
3. Workers block on queue (no busy-wait)
4. Configurable worker pool size

---

## 4. Core Entities (Top-Down)

```
Scheduler (orchestrator)
  ├── ConcurrentHashMap<String, ScheduledTask> taskRepo    (task registry)
  ├── LinkedBlockingQueue<ScheduledTask> queue             (producer-consumer)
  ├── HashMap<String, List<String>> adjList                (DAG graph — guarded by graphLock)
  ├── CopyOnWriteArrayList<TaskObserver> observers
  ├── Thread[] workers                                     (worker pool)
  ├── Thread schedulerLoop                                 (time-based dispatcher)
  │
  ├── ScheduledTask (id, name, action, scheduledTime, recurrenceInterval, parentTaskIds,
  │                  AtomicInteger status, AtomicInteger remainingParents, volatile cancelled)
  ├── TaskEvent (taskId, taskName, EventType, timestamp, exception)
  └── TaskObserver (interface) → ConsoleObserver
```

---

## 5. Entity Details

### Scheduler

| Field/Method | Description |
|---|---|
| `ConcurrentHashMap<String, ScheduledTask> taskRepo` | Thread-safe task registry — all tasks indexed by ID |
| `LinkedBlockingQueue<ScheduledTask> queue` | Producer-consumer work queue — workers block here |
| `HashMap<String, List<String>> adjList` | DAG adjacency list — parentId → list of childIds |
| `Object graphLock` | Private lock for DAG mutations |
| `CopyOnWriteArrayList<TaskObserver> observers` | Thread-safe observer list |
| `Thread[] workers` | Worker pool (configurable size) |
| `volatile boolean shutdownRequested` | Signal all threads to stop |
| `volatile boolean queueClosed` | Stop accepting new items |
| `schedule(id, name, action, at, interval, parentTaskIds)` | Single entry point — registers and potentially enqueues |
| `cancelTask(id) → boolean` | CAS PENDING/ENQUEUED → CANCELLED + propagate failure |
| `shutdown()` | Close queue → set flags → interrupt workers → join |
| `registerObserver(observer)` | Add lifecycle listener |

### ScheduledTask

| Field/Method | Description |
|---|---|
| `String id` | Unique task identifier |
| `String name` | Display name |
| `Runnable action` | The work to execute |
| `long scheduledTimeMs` | Absolute epoch millis -- when to run (default: now) |
| `long recurrenceIntervalMs` | 0 = one-shot, >0 = recurring interval in ms |
| `List<String> parentTaskIds` | Task IDs this depends on |
| `AtomicInteger status` | CAS-based state machine (ordinal of TaskStatus) |
| `AtomicInteger remainingParents` | Kahn's in-degree counter |
| `volatile boolean cancelled` | Per-task cancellation flag |
| `tryTransition(from, to) → boolean` | `status.compareAndSet(from.ordinal(), to.ordinal())` — only one thread wins |
| `isRecurring() → boolean` | recurrenceIntervalMs > 0 |

### TaskStatus (enum)

| Value | Meaning |
|---|---|
| `PENDING` | Registered, waiting for dependencies or scheduled time |
| `ENQUEUED` | In the work queue, waiting for a worker |
| `RUNNING` | A worker is executing the action |
| `COMPLETED` | Finished successfully |
| `FAILED` | Exception during execution or dependency failed |
| `CANCELLED` | Cancelled before execution |

### EventType (enum)

| Value | Meaning |
|---|---|
| `STARTED` | Worker began executing |
| `COMPLETED` | Worker finished successfully |
| `FAILED` | Exception or dependency failure |
| `CANCELLED` | Task was cancelled |

### TaskEvent

| Field/Method | Description |
|---|---|
| `String taskId, taskName` | Which task |
| `EventType eventType` | What happened |
| `long timestampMs` | Epoch millis -- when |
| `Exception exception` | Nullable — present on FAILED |

---

## 6. Interaction Flows

### Schedule a Task with Dependencies (Diamond DAG)
```
User schedules A (no parents):
  → register: in-degree = 0, time arrived → CAS PENDING→ENQUEUED → queue.add(A)
User schedules B (parent: A), C (parent: A), D (parents: B, C):
  → register B: in-degree = 1 (A not done). Stays PENDING.
  → register C: in-degree = 1. Stays PENDING.
  → register D: in-degree = 2. Stays PENDING.

Worker takes A → ENQUEUED→RUNNING → executes → RUNNING→COMPLETED
  → onCompleted(A):
      B.remainingParents.decrementAndGet() → 0 → PENDING→ENQUEUED → queue.add(B)
      C.remainingParents.decrementAndGet() → 0 → PENDING→ENQUEUED → queue.add(C)

Worker-1 takes B, Worker-2 takes C (run in parallel)
  → B completes: D.remainingParents = 2→1
  → C completes: D.remainingParents = 1→0 → PENDING→ENQUEUED → queue.add(D)

Worker takes D → executes → COMPLETED
```

### Failure Propagation
```
Task "fail" throws exception during execution:
  Worker: ENQUEUED→RUNNING → action throws → RUNNING→FAILED
  → propagateFailed("fail"):
      BFS queue: [fail]
      Process fail → children: [dep1]
        dep1: CAS PENDING→FAILED ✓ → notify(FAILED, "Dependency failed")
        BFS queue: [dep1]
      Process dep1 → children: [dep2]
        dep2: CAS PENDING→FAILED ✓ → notify(FAILED, "Dependency failed")
      Queue empty → done. Neither dep1 nor dep2 ever executes.
```

### Recurring Task
```
Schedule "hb" with interval = 2s:
  → register: in-degree = 0, time arrived → enqueue
  → Worker executes → COMPLETED
  → isRecurring() = true (intervalMs > 0) → register(id + nanoTime, name, action, nowMs+2000, intervalMs)
  → New task stays PENDING (time not arrived)
  → Scheduler loop polls every 100ms
  → After 2s: time arrived → PENDING→ENQUEUED → queue.add
  → Worker executes → re-registers → cycle continues
```

### Cancellation
```
scheduler.cancelTask("cancel-me"):
  → Get task from taskRepo
  → CAS PENDING→CANCELLED (or ENQUEUED→CANCELLED)
  → task.cancel() sets volatile flag
  → notify(CANCELLED)
  → propagateFailed: BFS mark all transitive children as FAILED

If task is already RUNNING or COMPLETED → CAS fails → returns false
```

### Graceful Shutdown
```
scheduler.shutdown():
  1. queueClosed = true        — no new items accepted into queue
  2. shutdownRequested = true   — signal all loops to stop
  3. Interrupt all workers      — unblock queue.take()
  4. Join all workers (10s timeout)

  Scheduler loop: checks shutdownRequested each 100ms → exits
  Workers: InterruptedException from take() → exits cleanly
```

### Scheduler Loop vs Worker — Division of Responsibility
```
Scheduler Loop (1 thread):
  OWNS time-based dispatch.
  Polls every 100ms: is the task PENDING? in-degree 0? time arrived? → ENQUEUE.
  Does NOT execute tasks.

Worker Pool (N threads):
  OWNS execution lifecycle.
  take() from queue → CAS ENQUEUED→RUNNING → run action →
    success: COMPLETED + Kahn's unlock children + reschedule recurring
    failure: FAILED + BFS propagate to dependents
  Does NOT check time or dependencies.
```

---

## 7. PlantUML Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

class Scheduler {
    - taskRepo : ConcurrentHashMap
    - queue : LinkedBlockingQueue
    - adjList : HashMap (graphLock)
    - observers : CopyOnWriteArrayList
    - workers : Thread[]
    - shutdownRequested : volatile boolean
    - queueClosed : volatile boolean
    + schedule(id, name, action, at, interval, parents)
    + cancelTask(id) : boolean
    + shutdown()
    + registerObserver(observer)
    - register()
    - onCompleted(taskId)
    - propagateFailed(taskId)
    - schedulerLoop()
    - workerLoop()
}

class ScheduledTask {
    - id : String
    - name : String
    - action : Runnable
    - scheduledTimeMs : long
    - recurrenceIntervalMs : long
    - parentTaskIds : List<String>
    - status : AtomicInteger
    - remainingParents : AtomicInteger
    - cancelled : volatile boolean
    + tryTransition(from, to) : boolean
    + getStatus() : TaskStatus
    + isRecurring() : boolean
}

enum TaskStatus {
    PENDING
    ENQUEUED
    RUNNING
    COMPLETED
    FAILED
    CANCELLED
}

enum EventType {
    STARTED
    COMPLETED
    FAILED
    CANCELLED
}

class TaskEvent {
    - taskId : String
    - taskName : String
    - eventType : EventType
    - timestampMs : long
    - exception : Exception
}

interface TaskObserver {
    + onEvent(event : TaskEvent)
}

class ConsoleObserver implements TaskObserver {
    - consoleLock : Object
    + onEvent(event)
}

Scheduler --> "*" ScheduledTask : manages
Scheduler --> "*" TaskObserver : notifies
Scheduler ..> TaskEvent : creates
ScheduledTask --> TaskStatus : CAS transitions
TaskEvent --> EventType

note right of Scheduler
  Two thread types:
  1. SchedulerLoop (1) — time-based dispatch
  2. Workers (N) — execution lifecycle
  Connected by LinkedBlockingQueue
end note

note right of ScheduledTask
  CAS on status via AtomicInteger
  Kahn's in-degree via AtomicInteger
  Only one thread wins any transition
end note

@enduml
```

---

## 8. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **CAS (Compare-and-Swap)** | ScheduledTask.tryTransition — AtomicInteger | Lock-free status transitions — only one thread wins |
| **Kahn's Algorithm** | register/onCompleted — AtomicInteger in-degree | DAG dependency resolution without topological sort upfront |
| **Producer-Consumer** | LinkedBlockingQueue (scheduler → workers) | Workers block waiting for work — no busy-wait |
| **BFS Propagation** | propagateFailed | Transitively fail all dependents on parent failure |
| **Observer** | TaskObserver / ConsoleObserver | Decoupled lifecycle event notification |

---

## 9. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `ScheduledTask.status` | `AtomicInteger` CAS | Lock-free — only one thread wins any transition |
| `ScheduledTask.remainingParents` | `AtomicInteger` | Safe atomic decrement when multiple parents complete concurrently |
| `ScheduledTask.cancelled` | `volatile boolean` | Workers check before executing — visible immediately |
| `taskRepo` | ConcurrentHashMap | Thread-safe concurrent reads/writes from all threads |
| `queue` | LinkedBlockingQueue | Workers block on take() — no busy-wait, no polling |
| `adjList` | `synchronized(graphLock)` | DAG adjacency list mutations need compound atomicity |
| `observers` | CopyOnWriteArrayList | Safe iteration during notification; rare writes |
| `shutdownRequested, queueClosed` | `volatile boolean` | All threads see the flags immediately |

### Why CAS on Status (not synchronized)?
```
Multiple threads race to transition a task:
  - Scheduler loop: PENDING → ENQUEUED (time arrived)
  - onCompleted: PENDING → ENQUEUED (parent finished)
  - cancelTask: PENDING → CANCELLED or ENQUEUED → CANCELLED
  - Worker: ENQUEUED → RUNNING
  - propagateFailed: PENDING → FAILED or ENQUEUED → FAILED

AtomicInteger.compareAndSet guarantees:
  Only ONE thread wins any given transition.
  No locks needed. No double-execution. No lost cancellations.
  Losers simply get false back — no blocking, no contention.
```

### Thread Model
```
Main thread       — schedules tasks, initiates shutdown
SchedulerLoop     — 1 thread, polls every 100ms for time-ready PENDING tasks
Worker-0..N       — N threads, block on queue.take(), execute tasks
                    Each worker: take → CAS ENQUEUED→RUNNING → run → complete/fail
```

---

## 10. Quick Reference — Interview Flow

```
1. "Task scheduler: manage work items with dependencies, scheduling, recurrence"

2. Two-thread-type architecture:
   SchedulerLoop — polls PENDING tasks, enqueues time-ready ones
   Workers — consume from BlockingQueue, execute, handle lifecycle

3. Kahn's algorithm for DAG:
   Each task has in-degree = number of incomplete parents
   Parent completes → atomically decrement children's in-degree
   In-degree hits 0 → ready to enqueue
   Diamond DAG: A→B, A→C, B+C→D — B and C run in parallel

4. CAS status transitions (AtomicInteger):
   PENDING → ENQUEUED → RUNNING → COMPLETED/FAILED
   Only one thread wins any transition — no double execution

5. Failure propagation:
   BFS from failed task through DAG edges
   TryTransition each child to FAILED — each only failed once

6. Cancellation:
   CAS PENDING/ENQUEUED → CANCELLED
   Propagate failure to dependents (they can't run without parent)

7. Recurring tasks:
   After completion, re-register with new scheduledTimeMs = now + intervalMs
   New task ID = original + nanoTime (unique)
   Scheduler loop picks it up when time arrives

8. Graceful shutdown:
   Close queue → set shutdown flag → interrupt workers → join

9. Concurrency summary:
   AtomicInteger CAS for status + in-degree (lock-free)
   ConcurrentHashMap for task registry
   LinkedBlockingQueue for producer-consumer (no busy-wait)
   synchronized(graphLock) for DAG mutations
   volatile for shutdown + cancelled flags
```

---

## 11. Comparison with Previous Systems

| Concept | Online Auction | BookMyShow | Task Scheduler |
|---------|----------------|------------|----------------|
| Resource | Auction (bids) | Seat (lock) | Task (execute) |
| Concurrency gate | synchronized (lock-based) | AtomicReference CAS | AtomicInteger CAS |
| Time dimension | Auction duration (endTime) | Lock TTL (5 min) | Scheduled time + recurrence interval |
| Competition | Highest bid wins | First to lock wins | First thread to CAS wins |
| Dependencies | None | None | DAG — Kahn's algorithm |
| Failure handling | N/A | Rollback locked seats | BFS propagation to all children |
| Recurring | N/A | N/A | Re-register with new time |
| Thread model | Main + scheduler | Main thread | Scheduler loop + worker pool |
| Queue | N/A | N/A | LinkedBlockingQueue (producer-consumer) |
| Shutdown | scheduler.shutdown() | N/A | Graceful — close queue, interrupt, join |
| New concepts | — | — | Kahn's DAG, BFS failure propagation, worker pool, producer-consumer, recurring tasks |

### Project Structure
```
_21_TaskScheduler/
├── entities/
│   ├── TaskStatus.java         (enum: PENDING/ENQUEUED/RUNNING/COMPLETED/FAILED/CANCELLED)
│   ├── EventType.java          (enum: STARTED/COMPLETED/FAILED/CANCELLED)
│   ├── TaskEvent.java          (immutable event — taskId, type, timestamp, exception)
│   ├── ScheduledTask.java      (CAS status + Kahn's in-degree + action + recurrence)
│   └── Scheduler.java          (orchestrator — worker pool + scheduler loop + DAG)
├── observer/
│   ├── TaskObserver.java       (interface)
│   └── ConsoleObserver.java
├── Main.java
└── TaskScheduler_Design.md
```
