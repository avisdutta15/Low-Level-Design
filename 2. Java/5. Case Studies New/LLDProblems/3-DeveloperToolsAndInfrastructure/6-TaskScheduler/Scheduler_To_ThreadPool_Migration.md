# Scheduler → Scheduler_ThreadPool — Migration Guide

## Table of Contents
- [1. What Changed and Why](#1-what-changed-and-why)
- [2. ExecutorService — What It Is](#2-executorservice--what-it-is)
- [3. ScheduledExecutorService — Replacing the Scheduler Loop](#3-scheduledexecutorservice--replacing-the-scheduler-loop)
- [4. Side-by-Side: Raw Threads vs ExecutorService](#4-side-by-side-raw-threads-vs-executorservice)
- [5. Callable and Future — Introduction](#5-callable-and-future--introduction)
- [6. How Callable/Future Are Used in Scheduler_ThreadPool](#6-how-callablefuture-are-used-in-scheduler_threadpool)
- [7. Architecture Diagrams](#7-architecture-diagrams)
- [8. Shutdown Comparison](#8-shutdown-comparison)
- [9. What Didn't Change](#9-what-didnt-change)

---

## 1. What Changed and Why

Scheduler.java manages threads manually: creates Thread objects, writes while-loops,
manages a LinkedBlockingQueue, and calls interrupt/join for shutdown. This is correct
but verbose — you're writing infrastructure that the JDK already provides.

Scheduler_ThreadPool.java replaces that infrastructure with ExecutorService, keeping
all the business logic (Kahn's algorithm, CAS, BFS propagation, recurring tasks) identical.

```
What was replaced:
  Thread[] workers + workerLoop()          →  ExecutorService (fixed thread pool)
  Thread schedulerThread + schedulerLoop() →  ScheduledExecutorService
  LinkedBlockingQueue + queue.take()       →  executor's internal queue (hidden)
  enqueue(task) → queue.add()             →  submitToPool(task) → workerPool.submit()
  manual interrupt() + join()              →  executor.shutdown() + awaitTermination()

What was added:
  Callable<Void> + Future<Void> per task   →  callers can wait on or cancel tasks
```

---

## 2. ExecutorService — What It Is

ExecutorService is a JDK interface that manages a pool of worker threads.
You give it work. It runs the work on its threads. You don't manage the threads.

### The Core Idea

```
Without ExecutorService (Scheduler.java):
  YOU create Thread objects
  YOU write the while-loop that pulls from a queue
  YOU handle interruption and shutdown

  ┌─────────────────────────────────────────────────┐
  │  Your Code                                      │
  │                                                 │
  │  Thread[] workers = new Thread[4];              │
  │  LinkedBlockingQueue<Task> queue = new ...;     │
  │                                                 │
  │  // You write the loop:                         │
  │  void workerLoop() {                            │
  │      while (!shutdown) {                        │
  │          Task t = queue.take();  // block       │
  │          t.run();                // execute     │
  │      }                                          │
  │  }                                              │
  │                                                 │
  │  // You start each thread:                      │
  │  for (int i = 0; i < 4; i++) {                  │
  │      workers[i] = new Thread(this::workerLoop); │
  │      workers[i].start();                        │
  │  }                                              │
  └─────────────────────────────────────────────────┘

With ExecutorService (Scheduler_ThreadPool.java):
  THE JDK creates threads, manages the queue, runs the loop

  ┌─────────────────────────────────────────────────┐
  │  Your Code                                      │
  │                                                 │
  │  ExecutorService pool =                         │
  │      Executors.newFixedThreadPool(4);           │
  │                                                 │
  │  // Just hand it work:                          │
  │  pool.submit(() -> task.run());                 │
  │  pool.submit(() -> task2.run());                │
  │                                                 │
  │  // Done. No loop. No queue. No thread mgmt.    │
  └─────────────────────────────────────────────────┘
```

### What Happens Inside ExecutorService

```
Executors.newFixedThreadPool(4) creates:

  ┌──────────────────────────────────────────────┐
  │            ExecutorService                    │
  │                                              │
  │  ┌────────────────────────────────────────┐  │
  │  │  Internal BlockingQueue (unbounded)    │  │
  │  │  [task1] [task2] [task3] ...           │  │
  │  └────────────────────────────────────────┘  │
  │                    │                         │
  │         ┌──────────┼──────────┐              │
  │         ▼          ▼          ▼              │
  │    ┌─────────┐ ┌─────────┐ ┌─────────┐      │
  │    │Worker-0 │ │Worker-1 │ │Worker-2 │ ...  │
  │    │ (loop)  │ │ (loop)  │ │ (loop)  │      │
  │    └─────────┘ └─────────┘ └─────────┘      │
  │                                              │
  │    Each worker runs an internal loop:        │
  │      while (running) {                       │
  │          task = queue.take();                 │
  │          task.run();                          │
  │      }                                       │
  │    YOU NEVER SEE THIS LOOP — it's internal   │
  └──────────────────────────────────────────────┘
```

This is exactly what Scheduler.java does manually with Thread[] + LinkedBlockingQueue + workerLoop().
ExecutorService just hides the plumbing.

### Common Factory Methods

```java
// Fixed pool — N threads, shared unbounded queue
ExecutorService fixed = Executors.newFixedThreadPool(4);    // ← we use this

// Cached pool — creates threads as needed, reuses idle ones (60s timeout)
ExecutorService cached = Executors.newCachedThreadPool();

// Single thread — 1 worker, tasks execute sequentially
ExecutorService single = Executors.newSingleThreadExecutor();

// Scheduled — for periodic/delayed tasks (see section 3)
ScheduledExecutorService scheduled = Executors.newScheduledThreadPool(1);
```

### Three Ways to Submit Work

```java
// 1. execute(Runnable) — fire and forget, no return value
pool.execute(() -> System.out.println("done"));

// 2. submit(Runnable) — returns Future<?> (result is always null)
Future<?> f1 = pool.submit(() -> System.out.println("done"));

// 3. submit(Callable<V>) — returns Future<V> with a result
Future<String> f2 = pool.submit(() -> { return "hello"; });
String result = f2.get();  // "hello"
```

---

## 3. ScheduledExecutorService — Replacing the Scheduler Loop

### The Problem

Scheduler.java runs a dedicated thread for time-based dispatch:

```java
// Scheduler.java — raw thread approach
Thread schedulerThread = new Thread(() -> schedulerLoop());
schedulerThread.start();

private void schedulerLoop() {
    while (!shutdownRequested) {
        Thread.sleep(100);              // ← you manage the sleep
        // scan and enqueue...
    }                                   // ← you manage the loop
}
```

### The Fix

ScheduledExecutorService handles the timing for you:

```java
// Scheduler_ThreadPool.java — executor approach
ScheduledExecutorService schedulerExecutor =
    Executors.newSingleThreadScheduledExecutor();

// "Call schedulerLoop() every 100ms, starting after 100ms"
schedulerExecutor.scheduleAtFixedRate(this::schedulerLoop, 100, 100, TimeUnit.MILLISECONDS);

private void schedulerLoop() {
    // ONE iteration — no while loop, no sleep
    // The executor calls this method every 100ms
    for (ScheduledTask task : taskRepo.values()) {
        // scan and submit...
    }
}
```

### Visual Comparison

```
Scheduler.java:
  ┌─ Your Thread ─────────────────────────────────┐
  │  while (!shutdown) {                          │
  │      sleep(100ms)  ──→  scan tasks  ──→  ...  │
  │      sleep(100ms)  ──→  scan tasks  ──→  ...  │
  │      sleep(100ms)  ──→  scan tasks  ──→  ...  │
  │  }                                            │
  └───────────────────────────────────────────────┘
  You write: the loop, the sleep, the shutdown check.

Scheduler_ThreadPool.java:
  ┌─ ScheduledExecutorService ────────────────────┐
  │  every 100ms:  call schedulerLoop()           │
  │  every 100ms:  call schedulerLoop()           │
  │  every 100ms:  call schedulerLoop()           │
  │  (stops on schedulerExecutor.shutdown())      │
  └───────────────────────────────────────────────┘
  You write: just the body of one scan.
```

---

## 4. Side-by-Side: Raw Threads vs ExecutorService

### Constructor

```java
// Scheduler.java
workers = new Thread[workerCount];
for (int i = 0; i < workerCount; i++) {
    Thread w = new Thread(() -> workerLoop());
    w.setDaemon(true);
    w.setName("Worker-" + i);
    w.start();
    workers[i] = w;
}
Thread schedulerThread = new Thread(() -> schedulerLoop());
schedulerThread.setDaemon(true);
schedulerThread.start();

// Scheduler_ThreadPool.java
workerPool = Executors.newFixedThreadPool(workerCount, r -> {
    Thread t = new Thread(r, "Worker-" + counter.getAndIncrement());
    t.setDaemon(true);
    return t;
});
schedulerExecutor = Executors.newSingleThreadScheduledExecutor(...);
schedulerExecutor.scheduleAtFixedRate(this::schedulerLoop, 100, 100, MILLISECONDS);
```

### Dispatching a Task

```java
// Scheduler.java — enqueue + workerLoop picks it up
private void enqueue(ScheduledTask task) {
    queue.add(task);        // put in LinkedBlockingQueue
}
// workerLoop takes from queue and executes...

// Scheduler_ThreadPool.java — submit directly to executor
private void submitToPool(ScheduledTask task) {
    Future<Void> future = workerPool.submit(() -> executeTask(task));
    futureRepo.put(task.getId(), future);
}

// The execution logic — one iteration of the old workerLoop, now a named method
private Void executeTask(ScheduledTask task) {
    // CAS, run, notify — same logic as workerLoop body
    return null;  // Void return type satisfies Callable<Void>
}
```

### Shutdown

```java
// Scheduler.java — manual
queueClosed = true;
shutdownRequested = true;
for (Thread w : workers) w.interrupt();
for (Thread w : workers) w.join(10_000);

// Scheduler_ThreadPool.java — executor API
schedulerExecutor.shutdown();
workerPool.shutdown();
if (!workerPool.awaitTermination(10, SECONDS)) {
    workerPool.shutdownNow();
}
```

---

## 5. Callable and Future — Introduction

### Runnable vs Callable

Runnable and Callable both represent "work to do on another thread."
The difference is what they return and what they can throw.

```java
// Runnable — void return, no checked exceptions
@FunctionalInterface
public interface Runnable {
    void run();
}

// Callable<V> — returns a value of type V, can throw checked exceptions
@FunctionalInterface
public interface Callable<V> {
    V call() throws Exception;
}
```

### Simple Example

```java
// Runnable — just does something
Runnable r = () -> System.out.println("hello");
r.run();  // returns void

// Callable — does something and returns a result
Callable<Integer> c = () -> {
    Thread.sleep(1000);     // simulate work
    return 42;              // return a result
};
Integer result = c.call();  // returns 42 (after 1 second)
```

When you don't need a return value, use Callable<Void> and return null:

```java
Callable<Void> task = () -> {
    doWork();
    return null;    // Void type — must return something, but it's always null
};
```

### What Is a Future?

A Future is a **receipt** for work submitted to an executor.
The work runs on a background thread. The Future lets you check on it later.

```
  Your thread                   Worker thread
  ───────────                   ─────────────
  Future f = pool.submit(task)
       │                        task starts running...
       │  (you do other work)   task still running...
       │                        task completes → result stored in Future
       │
  f.get() ──────────────────→  returns the stored result
```

### Future API

```java
ExecutorService pool = Executors.newFixedThreadPool(2);

// Submit a Callable — returns Future immediately
Future<String> future = pool.submit(() -> {
    Thread.sleep(2000);    // simulate 2 seconds of work
    return "done!";
});

// Meanwhile, the calling thread can do other things
System.out.println("Task submitted, doing other stuff...");

// Now wait for the result
String result = future.get();      // blocks until task finishes → "done!"
System.out.println(result);
```

Output:
```
Task submitted, doing other stuff...
done!
```

### Future Methods

```java
future.get()                     // Block until done, return result
future.get(5, TimeUnit.SECONDS)  // Block with timeout — throws TimeoutException if too slow
future.isDone()                  // Non-blocking: has the task finished?
future.isCancelled()             // Was it cancelled?
future.cancel(true)              // Request cancellation (true = interrupt the thread)
```

### What Happens When a Task Throws?

```java
Future<Void> f = pool.submit(() -> {
    throw new RuntimeException("Boom!");
});

// The exception doesn't surface until you call get()
f.get();  // throws ExecutionException wrapping RuntimeException("Boom!")
```

This is different from execute(Runnable), where exceptions are silently swallowed
unless you override the executor's afterExecute method.

### Full Worked Example — Computing in Parallel

```java
ExecutorService pool = Executors.newFixedThreadPool(3);

// Submit 3 independent computations
Future<Integer> f1 = pool.submit(() -> { Thread.sleep(1000); return 10; });
Future<Integer> f2 = pool.submit(() -> { Thread.sleep(1500); return 20; });
Future<Integer> f3 = pool.submit(() -> { Thread.sleep(500);  return 30; });

// All three run in parallel on 3 worker threads
// Total wall time ≈ 1.5 seconds (not 3 seconds)

int sum = f1.get() + f2.get() + f3.get();  // 10 + 20 + 30 = 60
System.out.println("Sum: " + sum);

pool.shutdown();
```

```
Timeline:
  t=0ms     f1 starts     f2 starts     f3 starts
  t=500ms                               f3 done (30)
  t=1000ms  f1 done (10)
  t=1500ms                f2 done (20)
  
  f1.get() returns 10 (was already done by the time we call it after f3)
  f2.get() returns 20 (blocks briefly until t=1500ms)
  f3.get() returns 30 (was already done at t=500ms)
```

---

## 6. How Callable/Future Are Used in Scheduler_ThreadPool

### submitToPool — Where Callable Lives

In Scheduler.java, tasks are put into a queue and a worker loop executes them.
There's no way for a caller to wait for a specific task to finish.

In Scheduler_ThreadPool, each task is submitted as a Callable<Void> and the
returned Future is stored. The lambda is extracted into a named method `executeTask`:

```java
private void submitToPool(ScheduledTask task) {
    if (workerPool.isShutdown()) return;

    // submit(() -> executeTask(task)) satisfies Callable<Void>
    // because executeTask returns Void (the class, not void the keyword)
    Future<Void> future = workerPool.submit(() -> executeTask(task));
    futureRepo.put(task.getId(), future);   // store the receipt
}

// One iteration of the old workerLoop — now a named method
// Return type is Void (not void) so it satisfies Callable<Void>
private Void executeTask(ScheduledTask task) {
    if (task.isCancelled()) return null;
    if (!task.tryTransition(ENQUEUED, RUNNING)) return null;

    notify(STARTED);
    try {
        task.getAction().run();         // execute the user's work
        task.tryTransition(RUNNING, COMPLETED);
        notify(COMPLETED);
        onCompleted(task.getId());      // Kahn's: unlock children
        // reschedule if recurring...
    } catch (Exception ex) {
        task.tryTransition(RUNNING, FAILED);
        notify(FAILED);
        propagateFailed(task.getId());
    }
    return null;    // Void — must return something, null is the only valid value
}
```

Why `Void` (capital V)?
- `void` is a keyword — you can't use it as a return type for a method that
  needs to satisfy `Callable<V>` (which requires `V call()` returning an object).
- `Void` is a class in `java.lang` — it's the boxed version of `void`.
- `Callable<Void>` means "a callable that returns nothing meaningful."
- `return null` is required because the method signature says it returns `Void`.
```

### Caller Usage — Blocking Until a Task Finishes

```java
// Schedule a task
scheduler.schedule("myTask", "My Task", () -> {
    Thread.sleep(2000);
    System.out.println("heavy work done");
});

// Get the Future receipt
Future<Void> f = scheduler.getFuture("myTask");

// Block until the task completes
f.get();
System.out.println("confirmed: myTask is done");

// Or check without blocking
if (f.isDone()) {
    System.out.println("already finished");
}

// Or wait with a timeout
try {
    f.get(1, TimeUnit.SECONDS);
} catch (TimeoutException e) {
    System.out.println("task didn't finish in 1 second");
}
```

### Cancellation via Future

```java
// Scheduler.java — only CAS-based cancellation
boolean cancelled = scheduler.cancelTask("myTask");

// Scheduler_ThreadPool.java — CAS + Future cancellation
boolean cancelled = scheduler.cancelTask("myTask");
// cancelTask() internally also calls: future.cancel(false)
// This tells the executor to skip the task if it hasn't started yet
```

### Flow Diagram: submitToPool → executeTask Execution

```
  register()                     submitToPool(task)              Worker thread
  ──────────                     ──────────────────              ─────────────
  Create ScheduledTask
  Add to taskRepo
  Build DAG edges
  in-degree == 0?
       │
       YES
       │
  CAS PENDING→ENQUEUED
       │
       ▼
  submitToPool(task) ──────→  workerPool.submit(() -> executeTask(task))
                                     │
                              returns Future<Void>
                                     │
                              futureRepo.put(id, future)
                                                           executeTask(task) runs:
                                                             CAS ENQUEUED→RUNNING
                                                             notify(STARTED)
                                                             task.getAction().run()
                                                             CAS RUNNING→COMPLETED
                                                             notify(COMPLETED)
                                                             onCompleted() → unlock children
                                                             return null (Void)
                                                             
  Caller:                                                  Future is now "done"
  future.get() ──────────────────────────────────────────→ returns null
```

---

## 7. Architecture Diagrams

### Scheduler.java Architecture

```
  ┌─────────────────────────────────────────────────────────┐
  │                      Scheduler.java                     │
  │                                                         │
  │  ┌─────────────┐    ┌──────────────────────────────┐    │
  │  │ schedulerLoop│    │   LinkedBlockingQueue        │    │
  │  │ (raw Thread) │───→│   [task1] [task2] [task3]    │    │
  │  │ while(true)  │    └──────────────┬───────────────┘    │
  │  │  sleep(100)  │                   │                    │
  │  │  scan tasks  │         ┌─────────┼─────────┐         │
  │  └─────────────┘         ▼         ▼         ▼         │
  │                     ┌─────────┐ ┌─────────┐ ┌─────────┐ │
  │                     │Worker-0 │ │Worker-1 │ │Worker-2 │ │
  │                     │raw Thrd │ │raw Thrd │ │raw Thrd │ │
  │                     │while(){ │ │while(){ │ │while(){ │ │
  │                     │ take()  │ │ take()  │ │ take()  │ │
  │                     │ run()   │ │ run()   │ │ run()   │ │
  │                     │}        │ │}        │ │}        │ │
  │                     └─────────┘ └─────────┘ └─────────┘ │
  │                                                         │
  │  You manage: Thread[], queue, workerLoop, schedulerLoop │
  └─────────────────────────────────────────────────────────┘
```

### Scheduler_ThreadPool.java Architecture

```
  ┌─────────────────────────────────────────────────────────┐
  │                 Scheduler_ThreadPool.java                │
  │                                                         │
  │  ┌──────────────────┐                                   │
  │  │ScheduledExecutor  │  calls schedulerLoop()           │
  │  │  (1 thread)       │  every 100ms automatically       │
  │  │  no while loop    │                                  │
  │  └──────────────────┘                                   │
  │          │                                              │
  │          │ submitToPool(task)                            │
  │          ▼                                              │
  │  ┌──────────────────────────────────────────────┐       │
  │  │        ExecutorService (fixed pool = 4)      │       │
  │  │                                              │       │
  │  │  ┌──────────────────────────────────────┐    │       │
  │  │  │  Internal Queue (hidden from you)    │    │       │
  │  │  │  [callable1] [callable2] [callable3] │    │       │
  │  │  └──────────────┬───────────────────────┘    │       │
  │  │        ┌────────┼────────┐                   │       │
  │  │        ▼        ▼        ▼                   │       │
  │  │   Worker-0  Worker-1  Worker-2  Worker-3     │       │
  │  │   (managed by ExecutorService internally)    │       │
  │  │                                              │       │
  │  │  submit() returns Future<Void>               │       │
  │  │  → stored in futureRepo                      │       │
  │  │  → caller can call future.get() to wait      │       │
  │  └──────────────────────────────────────────────┘       │
  │                                                         │
  │  You manage: nothing — just call submit() and shutdown()│
  └─────────────────────────────────────────────────────────┘
```

---

## 8. Shutdown Comparison

### Scheduler.java — Manual Shutdown

```java
public void shutdown() {
    queueClosed = true;              // stop enqueue() from adding
    shutdownRequested = true;        // signal loops to exit

    for (Thread w : workers)
        w.interrupt();               // unblock queue.take()

    for (Thread w : workers)
        w.join(10_000);              // wait up to 10s for each worker
}
```

Problems:
- queueClosed + queue.add() is not atomic (race)
- interrupt only works if the worker is blocked on take(), not if it's mid-task
- join with timeout — if a worker doesn't stop, it's just abandoned

### Scheduler_ThreadPool.java — Executor Shutdown

```java
public void shutdown() {
    schedulerExecutor.shutdown();     // stop scheduling loop

    workerPool.shutdown();            // stop accepting new submissions
                                     // running tasks continue to completion

    if (!workerPool.awaitTermination(10, SECONDS)) {
        workerPool.shutdownNow();    // force-stop: interrupt all workers
    }
}
```

Cleaner:
- shutdown() is atomic — no race between "stop accepting" and "add"
- awaitTermination blocks until all tasks finish or timeout
- shutdownNow() is the escalation — interrupts everything

```
  shutdown()                awaitTermination(10s)      shutdownNow()
  ──────────                ─────────────────────      ──────────────
  "No new tasks accepted"   "Wait for running tasks"   "Interrupt everything"
  (graceful)                (patient)                  (forceful — last resort)
```

---

## 9. What Didn't Change

The entire business logic is identical between Scheduler.java and Scheduler_ThreadPool.java:

```
✓ ConcurrentHashMap<String, ScheduledTask> taskRepo     — same
✓ HashMap<String, List<String>> adjList + graphLock      — same
✓ register() with Kahn's in-degree calculation           — same
✓ onCompleted() with atomic decrement                    — same
✓ propagateFailed() with BFS                             — same
✓ cancelTask() with CAS + BFS                            — same
✓ Recurring task re-registration                         — same
✓ CAS status transitions (AtomicInteger.compareAndSet)   — same
✓ Observer notifications (CopyOnWriteArrayList)          — same
```

The migration is purely about replacing thread management infrastructure.
No business logic, no algorithms, no data structures changed.

```
Scheduler.java                    Scheduler_ThreadPool.java
─────────────                     ─────────────────────────
Infrastructure: DIY               Infrastructure: JDK
Business logic: Kahn's + CAS      Business logic: Kahn's + CAS (identical)
```
