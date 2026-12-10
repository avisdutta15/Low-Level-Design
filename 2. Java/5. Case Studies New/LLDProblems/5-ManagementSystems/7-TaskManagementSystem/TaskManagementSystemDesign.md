# Task Management System -- LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities (Top-Down)](#4-core-entities-top-down)
- [5. Entity Details](#5-entity-details)
- [6. Interaction Flows](#6-interaction-flows)
- [7. Design Patterns](#7-design-patterns)
- [8. V1 -- State + Observer + Strategy + Composite](#8-v1----state--observer--strategy--composite)
- [9. V1 Limitations (Thread-Safety Issues)](#9-v1-limitations-thread-safety-issues)
- [10. V1 to V2](#10-v1-to-v2)
- [11. V2 -- Fully Thread-Safe](#11-v2----fully-thread-safe)
- [12. Concurrency](#12-concurrency)
- [13. Quick Reference -- Interview Flow](#13-quick-reference----interview-flow)
- [14. Comparison with Previous Systems](#14-comparison-with-previous-systems)

---

## 1. Problem Statement

Design a task management system where users create, assign, and track tasks through a status lifecycle. Tasks support subtasks (Composite), status transitions via State Pattern (V1) or per-task lock (V2), observer notifications, pluggable sort strategies, and thread-safe concurrent access.

---

## 2. Domain Notes

```
A TaskManagementSystem manages Users, Tasks, and TaskLists.
A Task has title, description, dueDate, priority, status, subtasks, tags, comments, and logs.
  Subtasks form a Composite -- parent completes only when ALL children are DONE.
  Status: TODO -> IN_PROGRESS -> DONE. Reopen: DONE/IN_PROGRESS -> TODO.
  TODO cannot skip to DONE directly (must go through IN_PROGRESS).

V1 uses State Pattern: TodoState, InProgressState, DoneState classes.
  Each state defines which transitions are valid. Invalid transitions print an error.
  Problem: state transitions are NOT atomic -- two threads can both "win" a transition.

V2 removes State Pattern classes and inlines the logic under a per-task lock.
  Check + set happens in one synchronized block -- atomic, no TOCTOU race.
  Lists replaced with CopyOnWriteArrayList (Java) / ImmutableList (C#).
  Assignment and priority changes also under lock.

A TaskList is a named collection of tasks (e.g., "Sprint 1").
Tags are categorization labels (HashSet in V1, CopyOnWriteArraySet in V2).
Comments are text entries by a user on a task.
ActivityLog records every change with a timestamp.

Observer: TaskObserver notified on status, assignment, priority, subtask changes.
  ActivityLogger is the concrete observer -- logs to console.
Strategy: TaskSortStrategy for pluggable sort (ByDueDate, ByPriority).
Singleton: TaskManagementSystem is the single coordination point.
```

---

## 3. Requirements

### Functional
1. Users can create, update, and delete tasks
2. Tasks have title, description, due date, priority, and status
3. Tasks can have subtasks; parent completes only when all subtasks are done
4. Status changes follow valid transition rules (TODO cannot go directly to DONE)
5. Tasks can be assigned to users
6. Tasks support tags for categorization
7. Tasks can have comments
8. System tracks activity history (creation, status changes, assignments)
9. Users can filter tasks by status, priority, and assignee
10. Tasks belong to task lists

### Non-Functional
1. Thread-safe -- concurrent access to tasks must not corrupt state
2. Per-task locking (V2) -- different tasks can be modified in parallel
3. Extensible -- new observers, sort strategies, task types
4. Testable -- components testable in isolation

---

## 4. Core Entities (Top-Down)

```
TaskManagementSystem (Singleton facade)
  |-- Map<String, User> users                 (ConcurrentHashMap)
  |-- Map<String, Task> tasks                 (ConcurrentHashMap)
  |-- Map<String, TaskList> taskLists         (ConcurrentHashMap)
  |-- TaskObserver logger                     (auto-attached to new tasks)
  |
  |-- Task (id, title, description, dueDate, priority, status)
  |     |-- subtasks: List<Task>              (Composite)
  |     |-- activityLogs: List<ActivityLog>
  |     |-- tags: Set<Tag>
  |     |-- comments: List<Comment>
  |     |-- observers: List<TaskObserver>
  |     +-- [V1] currentState: TaskState      (State Pattern)
  |         [V2] status: TaskStatus + lock    (inlined with per-task lock)
  |
  |-- TaskList (id, name, tasks)
  |-- User (id, name, email)
  |-- Tag (name)
  |-- Comment (id, content, author, timestamp)
  |-- ActivityLog (timestamp, description)
  |
  |-- [V1] TaskState (interface) -> TodoState, InProgressState, DoneState
  |-- TaskObserver (interface) -> ActivityLogger
  +-- TaskSortStrategy (interface) -> SortByDueDate, SortByPriority
```

---

## 5. Entity Details

### Task

| Field/Method | Description |
|---|---|
| `String id` | UUID |
| `String title, description` | Task details |
| `LocalDate dueDate` | When it's due |
| `TaskPriority priority` | LOW, MEDIUM, HIGH, CRITICAL |
| `[V1] TaskState currentState` | State Pattern -- delegates transitions |
| `[V2] TaskStatus status + Object lock` | Enum + per-task lock -- inlined transitions |
| `List<Task> subtasks` | Composite -- parent can't complete until all children DONE |
| `List<ActivityLog> activityLogs` | Append-only change history |
| `Set<Tag> tags` | Categorization labels |
| `List<Comment> comments` | User comments |
| `List<TaskObserver> observers` | Notified on changes |
| `startProgress()` | TODO -> IN_PROGRESS |
| `completeTask()` | IN_PROGRESS -> DONE (only if all subtasks DONE) |
| `reopenTask()` | DONE/IN_PROGRESS -> TODO |
| `assign(User)` | Set assignee, log change, notify |
| `updatePriority(TaskPriority)` | Change priority, log, notify |
| `isComposite()` | Has subtasks? |

### User

| Field/Method | Description |
|---|---|
| `String id, name, email` | Immutable identity |

### TaskList

| Field/Method | Description |
|---|---|
| `String id, name` | Identity |
| `List<Task> tasks` | V1: ArrayList, V2: CopyOnWriteArrayList / ImmutableList |

### TaskManagementSystem (Singleton Facade)

| Field/Method | Description |
|---|---|
| `createUser(name, email) -> User` | Register user |
| `createTask(title, desc, dueDate, priority, createdBy) -> Task` | Create + auto-attach logger |
| `deleteTask(id)` | Remove from registry |
| `listTasksByStatus(status) -> List<Task>` | Filter by status |
| `listTasksByUser(userId) -> List<Task>` | Filter by assignee |
| `searchTasks(keyword, sortStrategy) -> List<Task>` | Search title/desc/tags + pluggable sort |

### Enums

```
TaskStatus:   TODO, IN_PROGRESS, DONE
TaskPriority: LOW, MEDIUM, HIGH, CRITICAL
```

---

## 6. Interaction Flows

### Create Task + Assign + Subtasks

```
1. createTask("Build login", ..., alice) -> Task(TODO)
2. task.assign(alice) -> log "Assigned: unassigned -> Alice", notify
3. sub1 = createTask("Google OAuth", ..., alice)
4. task.addSubtask(sub1) -> log "Subtask added", notify
```

### Status Transitions (V1 and V2)

```
task.startProgress()       TODO -> IN_PROGRESS
task.completeTask()        IN_PROGRESS -> DONE (if all subtasks DONE)
task.reopenTask()          DONE -> TODO (or IN_PROGRESS -> TODO)

Invalid:
  task.completeTask() from TODO -> rejected ("start progress first")
  task.completeTask() with pending subtasks -> rejected ("subtasks not all done")
```

### Subtask Guard (Composite)

```
task1.addSubtask(sub1)
task1.addSubtask(sub2)

task1.startProgress()
task1.completeTask()          // FAILS: subtasks not done

sub1.startProgress(); sub1.completeTask()   // sub1: DONE
sub2.startProgress(); sub2.completeTask()   // sub2: DONE

task1.completeTask()          // NOW succeeds -- all subtasks DONE
```

### Search with Sort

```
system.searchTasks("OAuth", new SortByPriority())
  -> filter tasks where title/description/tags contain "OAuth"
  -> sort by priority descending (CRITICAL first)
  -> return sorted list
```

---

## 7. Design Patterns

| Pattern | V1 | V2 | Where | Why |
|---|---|---|---|---|
| **State** | Y | Removed | TodoState/InProgressState/DoneState | Valid transitions per state. Removed in V2 because check+set must be atomic under one lock. |
| **Observer** | Y | Y | TaskObserver -> ActivityLogger | Decouple notifications from task logic |
| **Strategy** | Y | Y | TaskSortStrategy -> SortByDueDate, SortByPriority | Pluggable sort algorithms |
| **Composite** | Y | Y | Task.subtasks (parent -> children) | Parent can't complete until all children DONE |
| **Singleton** | Y | Y | TaskManagementSystem | Single coordination point |

---

## 8. V1 -- State + Observer + Strategy + Composite

### State Pattern (V1 -- transition logic in state classes)

```java
// Java V1
public class TodoState implements TaskState {
    public void startProgress(Task task) {
        task.setState(new InProgressState());  // TODO -> IN_PROGRESS
        task.addLog("Status: TODO -> IN_PROGRESS");
        task.notifyObservers("Status changed to IN_PROGRESS");
    }
    public void completeTask(Task task) {
        System.out.println("[Error] Cannot complete directly from TODO.");
    }
}

public class InProgressState implements TaskState {
    public void completeTask(Task task) {
        if (task.isComposite() &&
            task.getSubtasks().stream().anyMatch(s -> s.getStatus() != TaskStatus.DONE)) {
            System.out.println("[Error] Subtasks not all done.");
            return;
        }
        task.setState(new DoneState());  // IN_PROGRESS -> DONE
    }
}
```

### Status Transition Diagram

```
                  StartProgress               CompleteTask
  [TODO] --------------------------> [IN_PROGRESS] -----------------> [DONE]
    ^                                      |                            |
    |              ReopenTask              |          ReopenTask        |
    +--------------------------------------+----------------------------+

Invalid transitions (rejected with error):
  TODO -> DONE (must go through IN_PROGRESS)
  DONE -> IN_PROGRESS (must reopen to TODO first)
```

---

## 9. V1 Limitations (Thread-Safety Issues)

### Issue 1: State Transition Race (TOCTOU)

```
Two threads call startProgress() on a TODO task simultaneously:

Thread A: reads _currentState = TodoState
  -> TodoState.startProgress(): task.setState(new InProgressState())

Thread B: reads _currentState = TodoState (BEFORE A's write visible!)
  -> TodoState.startProgress(): task.setState(new InProgressState()) AGAIN

Result: Both succeed. Double transition, two log entries, two notifications.
Should only happen once.
```

### Issue 2: Subtask Guard Race

```
Parent: IN_PROGRESS, subtasks: [sub1(DONE), sub2(IN_PROGRESS)]

Thread A: sub2.completeTask() -> sub2 becomes DONE
Thread B: parent.completeTask() -> checks subtasks...
Thread C: sub2.reopenTask() -> sub2 goes back to TODO

If Thread B reads sub2 as DONE (after A) but Thread C reopens it:
  parent.setState(DoneState) -- parent DONE but sub2 is TODO!
  INCONSISTENT STATE.
```

### Issue 3: List Concurrent Modification

```
Thread A: task.completeTask() -> iterates _subtasks (foreach)
Thread B: task.addSubtask(newSubtask) -> _subtasks.add(...)

Result: ConcurrentModificationException (Java) / InvalidOperationException (C#)
```

### Issue 4: Observer List Race

```
Thread A: task.notifyObservers("...") -> iterates _observers list
Thread B: task.addObserver(newLogger) -> _observers.add(...)

Result: Same crash -- collection modified during enumeration.
```

### Issue 5: Assignment Race

```
Thread A: task.assign(alice) -> Assignee = alice
Thread B: task.assign(bob) -> Assignee = bob

Both succeed, last write wins. Activity log shows both but final state is ambiguous.
```

---

## 10. V1 to V2

### What Changed

| Aspect | V1 | V2 |
|---|---|---|
| State transitions | External state classes, unprotected | Per-task lock, inline check+set atomic |
| State representation | `TaskState` classes | `TaskStatus` enum (logic in Task methods) |
| Subtask guard | Checked then set separately (TOCTOU) | Check + set in one `lock` block |
| Subtasks, comments, logs | `ArrayList` / `List` (crash on concurrent modify) | `CopyOnWriteArrayList` (Java) / `ImmutableList` (C#) |
| Tags | `HashSet` (not thread-safe) | `CopyOnWriteArraySet` (Java) / `ImmutableHashSet` (C#) |
| Observers | `ArrayList` / `List` (crash) | `CopyOnWriteArrayList` / `ImmutableList` (snapshot iteration) |
| Assignment/Priority | Plain setters (race) | Under per-task `lock` |

### Why State Pattern Classes Were Removed in V2

```
V1: task.startProgress()
      -> _currentState.startProgress(this)      // delegates to external class
        -> task.setState(new InProgressState())  // UNPROTECTED write

V2: task.startProgress()
      -> synchronized(lock) {
           if (status != TODO) return false;     // check
           status = IN_PROGRESS;                 // set (atomic with check)
         }

The check + transition MUST be atomic under one lock.
External state classes calling task.setState() cannot safely participate
in the lock without complex re-entrancy.
A TaskStatus enum is simpler and still enforces transition rules.
```

---

## 11. V2 -- Fully Thread-Safe

### Atomic State Transitions (per-task lock)

```java
// Java V2
public boolean startProgress() {
    synchronized (lock) {
        if (status != TaskStatus.TODO) {
            System.out.printf("    [Error] Cannot start -- status is %s%n", status);
            return false;
        }
        status = TaskStatus.IN_PROGRESS;
    }
    addLog("Status: TODO -> IN_PROGRESS");
    notifyObservers("Status changed to IN_PROGRESS");
    return true;
}

public boolean completeTask() {
    synchronized (lock) {
        if (status != TaskStatus.IN_PROGRESS) return false;
        // Subtask guard + status change are ATOMIC under same lock
        if (subtasks.stream().anyMatch(s -> s.getStatus() != TaskStatus.DONE)) return false;
        status = TaskStatus.DONE;
    }
    addLog("Status: IN_PROGRESS -> DONE");
    notifyObservers("Status changed to DONE");
    return true;
}
```

### CopyOnWriteArrayList for Collections (Java)

```java
// V2: safe to add while iterating -- no ConcurrentModificationException
private final List<Task> subtasks = new CopyOnWriteArrayList<>();
private final List<TaskObserver> observers = new CopyOnWriteArrayList<>();

public void addSubtask(Task subtask) { subtasks.add(subtask); }

public void notifyObservers(String message) {
    for (TaskObserver obs : observers) {  // snapshot iterator
        obs.update(this, message);
    }
}
```

### ImmutableList for Collections (C#)

```csharp
// V2: atomic reference swap, snapshot-safe iteration
private ImmutableList<Task> _subtasks = ImmutableList<Task>.Empty;
private ImmutableList<ITaskObserver> _observers = ImmutableList<ITaskObserver>.Empty;

public void AddSubtask(Task subtask) {
    ImmutableInterlocked.Update(ref _subtasks, list => list.Add(subtask));
}

public void NotifyObservers(string message) {
    var snapshot = _observers;  // immutable -- safe to iterate
    foreach (var obs in snapshot) obs.Update(this, message);
}
```

### Concurrent Race Example

```
Task status = TODO
Thread A: task.startProgress()
Thread B: task.startProgress()

T1  Thread A: lock(lock) <- ACQUIRED
    Thread B: lock(lock) <- BLOCKED

T2  Thread A (inside lock): status == TODO -> status = IN_PROGRESS
    EXIT lock. Notify. return true.

T3  Thread B: lock(lock) <- ACQUIRED
    status == TODO? NO (it's IN_PROGRESS now!)
    return false.

Result: Exactly one wins. No double-transition. No duplicate logs.
```

---

## 12. Concurrency

| Component | V1 | V2 | Why |
|---|---|---|---|
| Task.status | Unprotected `TaskState` | `synchronized(lock)` per task | Atomic check+set, no TOCTOU |
| Task.subtasks | `ArrayList` | `CopyOnWriteArrayList` / `ImmutableList` | Safe concurrent iteration + modification |
| Task.observers | `ArrayList` | `CopyOnWriteArrayList` / `ImmutableList` | Safe add during notification |
| Task.tags | `HashSet` | `CopyOnWriteArraySet` / `ImmutableHashSet` | Thread-safe set |
| Task.comments, logs | `ArrayList` | `CopyOnWriteArrayList` / `ImmutableList` | Safe append + iterate |
| Task.assignee, priority | Plain setters | Under per-task `lock` | No write-write race |
| TaskManagementSystem maps | `ConcurrentHashMap` | `ConcurrentHashMap` | Thread-safe registry |

```
Why per-task lock (not global)?
  Different tasks can be modified in parallel (no contention).
  Only same-task operations serialize against each other.
  Scales to thousands of tasks without a bottleneck.

Why CopyOnWriteArrayList (Java) / ImmutableList (C#)?
  Writes are rare (add subtask, add observer).
  Reads are frequent (iterate for notification, check subtask status).
  Snapshot semantics: iteration continues on old list while new items are added.
  No crash, no lock on the read path.
```

---

## 13. Quick Reference -- Interview Flow

```
1. Clarify: tasks with subtasks, status transitions, concurrent access
2. Entities: User, Task (subtasks, tags, comments, logs), TaskList, TaskManagementSystem
3. State Pattern (V1): TodoState, InProgressState, DoneState
4. Composite: subtask guard (parent can't complete until all children DONE)
5. Observer: ActivityLogger notified on all changes
6. Strategy: SortByDueDate, SortByPriority
7. When asked "make it thread-safe" (V2):
   a. Remove State Pattern -- inline under per-task lock
   b. Replace ArrayList with CopyOnWriteArrayList / ImmutableList
   c. Put assignment/priority under same lock
8. Explain WHY State Pattern was removed: check+set must be atomic
```

---

## 14. Comparison with Previous Systems

| Aspect | TaskManagement | Library | Hotel | Restaurant |
|---|---|---|---|---|
| Binding entity | Task (self-contained) | BorrowSlip | Reservation | Order |
| State management | V1: State Pattern, V2: per-task lock | CAS on AtomicInteger | Per-room synchronized | Per-OrderItem nextState() |
| Composite | Subtasks (parent->children) | -- | -- | -- |
| Observer | ActivityLogger | NotificationService | HotelObserver | Waiter (RestaurantObserver) |
| Strategy | SortByDueDate/Priority | FineStrategy | -- | -- |
| Collection safety | V2: CopyOnWriteArrayList | CopyOnWriteArrayList | CopyOnWriteArrayList | CopyOnWriteArrayList |
| Unique to this problem | State Pattern removed for concurrency | Two-phase CAS | Date-overlap detection | Producer-consumer kitchen |

### Project Structure (Java V2)

```
taskmanagementsystemv2/
|-- entities/
|   |-- Task.java                (per-task lock, CopyOnWriteArrayList, inline transitions)
|   |-- TaskList.java            (CopyOnWriteArrayList)
|   |-- TaskManagementSystem.java (Singleton facade, ConcurrentHashMap)
|   |-- User.java                (immutable)
|   |-- Tag.java                 (equals/hashCode by name)
|   |-- Comment.java             (immutable after creation)
|   +-- ActivityLog.java         (immutable)
|-- observer/
|   |-- TaskObserver.java        (interface)
|   +-- ActivityLogger.java      (concrete: logs to console)
|-- strategy/
|   |-- TaskSortStrategy.java    (interface)
|   |-- SortByDueDate.java
|   +-- SortByPriority.java
|-- enums/
|   |-- TaskStatus.java          (TODO, IN_PROGRESS, DONE)
|   +-- TaskPriority.java        (LOW, MEDIUM, HIGH, CRITICAL)
+-- Main.java                    (concurrent demo scenarios)
```
