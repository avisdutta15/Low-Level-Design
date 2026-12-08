# Developer Tools & Infrastructure -- Interview Revision Notes

Quick-reference patterns, approaches, and concurrency techniques extracted from:
URLShortener, LoggingFramework (V1/V2), RateLimiter (V1/V2), InMemoryFileSystem (V1/V2), TaskScheduler (V1/V2).

---

## Table of Contents

- [1. Strategy Pattern -- The Category's Backbone](#1-strategy-pattern----the-categorys-backbone)
- [2. URL Shortener -- Base62 Encoding and Code Generation](#2-url-shortener----base62-encoding-and-code-generation)
- [3. Rate Limiter -- Five Algorithms Compared](#3-rate-limiter----five-algorithms-compared)
- [4. Token Bucket vs Leaky Bucket](#4-token-bucket-vs-leaky-bucket)
- [5. Token Bucket Drift Prevention](#5-token-bucket-drift-prevention)
- [6. Composite Pattern -- File System Tree](#6-composite-pattern----file-system-tree)
- [7. Command Pattern -- Shell Commands](#7-command-pattern----shell-commands)
- [8. Producer-Consumer -- Async Logging and Task Workers](#8-producer-consumer----async-logging-and-task-workers)
- [9. Decorator -- Transparent Async Wrapping](#9-decorator----transparent-async-wrapping)
- [10. DAG Dependency Resolution -- Kahn's Algorithm](#10-dag-dependency-resolution----kahns-algorithm)
- [11. CAS State Machine -- Lock-Free Transitions](#11-cas-state-machine----lock-free-transitions)
- [12. BFS Failure Propagation](#12-bfs-failure-propagation)
- [13. Lazy Eviction -- TTL Without Background Sweeper](#13-lazy-eviction----ttl-without-background-sweeper)
- [14. Copy-on-Write for Hot Read Paths](#14-copy-on-write-for-hot-read-paths)
- [15. Concurrency Toolkit Summary](#15-concurrency-toolkit-summary)
- [16. Version Progression Pattern](#16-version-progression-pattern)
- [17. Cross-Problem Pattern Matrix](#17-cross-problem-pattern-matrix)
- [18. Interview Approach (5-minute plan)](#18-interview-approach-5-minute-plan)

---

## 1. Strategy Pattern -- The Category's Backbone

Every problem in this category uses Strategy:

```
URLShortener:    CodeGenerator     → CounterBase62, RandomBase62, HashBased
RateLimiter:     RateLimiter       → TokenBucket, LeakyBucket, FixedWindow, SlidingLog
LoggingFramework:IFormatter        → TextFormatter, JsonFormatter
                 IAppender         → ConsoleAppender, FileAppender
InMemoryFileSystem: ListingStrategy → SimpleListing, DetailedListing
TaskScheduler:   (implicit)        → task action is a Runnable/Callable
```

**Rule:** whenever the "how" varies but the "what" is the same, extract an interface.

---

## 2. URL Shortener -- Base62 Encoding and Code Generation

### Three strategies

```java
// 1. Counter (guaranteed unique, O(1), sequential/predictable)
public class CounterBase62Generator implements CodeGenerator {
    private final AtomicLong counter = new AtomicLong(100000);
    public String generate(String longUrl) {
        return encode(counter.incrementAndGet());
    }
}

// 2. Random (unpredictable, needs collision check)
public class RandomBase62Generator implements CodeGenerator {
    public String generate(String longUrl) {
        // 6 chars from [0-9a-zA-Z], ThreadLocalRandom for no contention
    }
}

// 3. Hash (idempotent -- same URL = same code, collisions possible)
public class HashBasedGenerator implements CodeGenerator {
    public String generate(String longUrl) {
        // MD5(url) → first 8 bytes → long → base62 → first 6 chars
    }
}
```

### Base62 encoding

```java
private static final String BASE62 = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

public static String encode(long id) {
    StringBuilder sb = new StringBuilder();
    while (id > 0) {
        sb.append(BASE62.charAt((int)(id % 62)));
        id /= 62;
    }
    return sb.reverse().toString();  // 6 chars = 62^6 ≈ 56 billion codes
}
```

### Dedup + TTL + Click analytics

```
Dedup:     longToCode reverse index — same URL returns existing code (if not expired)
TTL:       Lazy eviction — checked on resolve(), expired entries removed on access
Analytics: AtomicInteger clickCount incremented on every resolve()
```

---

## 3. Rate Limiter -- Five Algorithms Compared

```
| Algorithm          | Accuracy         | Memory | Burst          | Use Case           |
|--------------------|------------------|--------|----------------|--------------------|
| Fixed Window       | Boundary burst   | O(1)   | Double at edge | Simple APIs        |
| Sliding Window Log | Exact            | O(N)   | No burst       | Exact enforcement  |
| Sliding Window Ctr | Approximate      | O(1)   | Smoother       | Balanced           |
| Token Bucket       | Burst + steady   | O(1)   | Controlled     | Industry standard  |
| Leaky Bucket       | Fixed output     | O(1)   | Never bursts   | Traffic shaping    |
```

### Fixed Window -- boundary burst problem

```
Window: 1 second. Limit: 5 requests.
  5 requests at 0:59 + 5 requests at 1:01 = 10 in 2 real seconds.
  Each window allows 5, but the boundary lets double through.
```

### Sliding Window Log -- exact but memory-heavy

```java
Queue<Long> timestamps = new LinkedList<>();

public boolean tryAcquire() {
    long now = System.currentTimeMillis();
    while (!timestamps.isEmpty() && timestamps.peek() < now - windowSizeMs) {
        timestamps.poll();  // evict expired
    }
    if (timestamps.size() < maxRequests) {
        timestamps.add(now);
        return true;
    }
    return false;
}
```

---

## 4. Token Bucket vs Leaky Bucket

```
Token Bucket:                           Leaky Bucket:
  Starts FULL (capacity tokens)           Starts EMPTY (0 water)
  Request consumes 1 token                Request adds 1 water
  Tokens refill over time                 Water leaks at fixed rate
  ALLOWS bursts up to capacity            NEVER allows bursts
  Then rate-limited                       Output is always steady
  AWS, Stripe, most prod systems          Traffic shaping, network throttling
```

---

## 5. Token Bucket Drift Prevention

```
V1 (continuous, double tokens):
  tokensToAdd = elapsed * refillRate
  lastRefillTime = now                ← safe with doubles

V2 (cycle-based, int tokens):
  cyclesPassed = elapsed / refillIntervalMs     (integer division)
  tokensToAdd = cyclesPassed * tokensPerCycle
  lastRefillTime += cyclesPassed * refillIntervalMs   ← NOT "= now"

Why? With int tokens, setting lastRefillTime = now loses the sub-cycle remainder.
  Example: interval=1000ms, elapsed=2500ms
    cyclesPassed = 2 (not 2.5)
    lastRefillTime += 2000 (remainder 500ms carries to next call)
    If set to now, those 500ms are lost. Over many calls, drift compounds.

Leaky Bucket uses double waterLevel → lastLeakTime = now IS safe (no discrete cycles).
```

---

## 6. Composite Pattern -- File System Tree

```java
// Abstract base -- both Directory and File are "nodes"
public abstract class FileSystemNode {
    protected final String name;
    protected Directory parent;
    public abstract boolean isDirectory();
}

// Container: holds children of type FileSystemNode (Composite)
public class Directory extends FileSystemNode {
    private final Map<String, FileSystemNode> children;  // key = name
    public void addChild(FileSystemNode node) {
        node.parent = this;
        if (children.putIfAbsent(node.getName(), node) != null) {
            throw new RuntimeException("Already Exists: " + node.getName());
        }
    }
    public boolean isDirectory() { return true; }
}

// Leaf: holds content
public class File extends FileSystemNode {
    private String content = "";
    public int getSize() { return content.length(); }
    public boolean isDirectory() { return false; }
}
```

Directory can hold Files or other Directories uniformly -- classic Composite.

---

## 7. Command Pattern -- Shell Commands

InMemoryFileSystem V2 uses Command for shell extensibility:

```java
public interface Command {
    void execute(FileSystem fs, String[] args);
}

// Shell dispatches by name
Map<String, Command> commands = new HashMap<>();
commands.put("mkdir", new MkdirCommand());
commands.put("cd", new CdCommand());
commands.put("ls", new LsCommand());
// New command = new class + one put() line. No switch statement.

public void execute(String input) {
    String[] parts = parseInput(input);
    Command cmd = commands.get(parts[0]);
    if (cmd == null) { System.out.println("Unknown command: " + parts[0]); return; }
    try { cmd.execute(fileSystem, Arrays.copyOfRange(parts, 1, parts.length)); }
    catch (RuntimeException e) { System.out.println("Error: " + e.getMessage()); }
}
```

---

## 8. Producer-Consumer -- Async Logging and Task Workers

### Logging: AsyncLogger wrapping sync Logger

```
Producer (app thread): logger.Info("msg") → enqueue(LogMessage) into BlockingQueue
Consumer (1 thread):   blocks on queue.take() → batches up to N → flushBatch() to inner Logger
```

```csharp
// C# with BlockingCollection (bounded for back-pressure)
private readonly BlockingCollection<LogMessage> _queue = new(capacity: 1000);

private void Enqueue(LogMessage msg) {
    if (!_queue.TryAdd(msg)) { /* queue full: drop or block */ }
}

private void ProcessQueue() {
    while (!_queue.IsCompleted) {
        if (_queue.TryTake(out var msg, timeout)) {
            batch.Add(msg);
            while (batch.Count < batchSize && _queue.TryTake(out var extra))
                batch.Add(extra);  // greedy drain without blocking
            FlushBatch(batch);
        }
    }
    // Drain remaining after CompleteAdding()
    while (_queue.TryTake(out var remaining)) FlushBatch(List.of(remaining));
}
```

### TaskScheduler: manual thread pool

```java
// V1: manual threads blocking on LinkedBlockingQueue
LinkedBlockingQueue<ScheduledTask> queue = new LinkedBlockingQueue<>();
Thread[] workers = new Thread[poolSize];

// Worker loop
void workerLoop() {
    while (!shutdownRequested) {
        ScheduledTask task = queue.take();  // blocks, no busy-wait
        // CAS ENQUEUED → RUNNING → execute → COMPLETED/FAILED
    }
}
```

---

## 9. Decorator -- Transparent Async Wrapping

Logging V2 uses Decorator to add async behavior without changing the caller's API:

```
ILogger logger = new Logger();                    // sync
ILogger asyncLogger = new AsyncLogger(logger);    // async decorator

// Caller uses same interface:
asyncLogger.Info("msg");  // non-blocking, queued internally
```

Same pattern for per-appender async:

```
IAppender console = new ConsoleAppender();
IAppender asyncConsole = new AsyncAppender(console);  // own queue + thread
logger.AddAppender(asyncConsole);
// Slow DB appender doesn't block fast console appender
```

---

## 10. DAG Dependency Resolution -- Kahn's Algorithm

TaskScheduler uses Kahn's for topological ordering with parallel execution:

```java
// On register: count incomplete parents → set in-degree
task.remainingParents = new AtomicInteger(incompleteParentCount);

// On parent completion: atomic decrement
void onCompleted(String parentId) {
    for (String childId : adjList.get(parentId)) {
        ScheduledTask child = taskRepo.get(childId);
        if (child.remainingParents.decrementAndGet() == 0) {
            // All parents done → enqueue child
            if (child.tryTransition(PENDING, ENQUEUED)) {
                queue.add(child);
            }
        }
    }
}
```

```
Diamond DAG: A → B, A → C, B+C → D

A completes → B in-degree 1→0 (enqueue), C in-degree 1→0 (enqueue)
B and C run in parallel
B completes → D in-degree 2→1
C completes → D in-degree 1→0 (enqueue)
D runs
```

---

## 11. CAS State Machine -- Lock-Free Transitions

TaskScheduler uses AtomicInteger for lock-free status transitions:

```java
public class ScheduledTask {
    private final AtomicInteger status = new AtomicInteger(PENDING.ordinal());

    public boolean tryTransition(TaskStatus from, TaskStatus to) {
        return status.compareAndSet(from.ordinal(), to.ordinal());
    }
}

// Multiple threads race:
// Scheduler loop:    PENDING → ENQUEUED
// Worker thread:     ENQUEUED → RUNNING → COMPLETED/FAILED
// cancelTask():      PENDING/ENQUEUED → CANCELLED
// propagateFailed(): PENDING/ENQUEUED → FAILED
// Only ONE thread wins any transition. Losers get false. No locks needed.
```

---

## 12. BFS Failure Propagation

When a task fails, all transitive dependents are also failed:

```java
void propagateFailed(String failedTaskId) {
    Queue<String> bfsQueue = new LinkedList<>();
    bfsQueue.add(failedTaskId);
    while (!bfsQueue.isEmpty()) {
        String current = bfsQueue.poll();
        for (String childId : adjList.getOrDefault(current, List.of())) {
            ScheduledTask child = taskRepo.get(childId);
            // CAS ensures each task only failed once
            if (child.tryTransition(PENDING, FAILED) ||
                child.tryTransition(ENQUEUED, FAILED)) {
                notifyObservers(FAILED, childId, "Dependency failed");
                bfsQueue.add(childId);  // propagate further
            }
        }
    }
}
```

---

## 13. Lazy Eviction -- TTL Without Background Sweeper

URL Shortener uses lazy TTL checks (no background thread):

```java
public String resolve(String code) {
    ShortURL url = codeToUrl.get(code);
    if (url == null) return null;
    if (url.isExpired()) {
        codeToUrl.remove(code);
        longToCode.remove(url.getLongUrl());
        return null;  // expired, cleaned up
    }
    url.incrementClicks();
    return url.getLongUrl();
}
```

**Tradeoff:** no background thread complexity, but expired entries linger until accessed. Good enough for most cases. Production could add a periodic cleanup task.

---

## 14. Copy-on-Write for Hot Read Paths

Logging Framework's core challenge: `Log()` iterates appender list (millions of calls/sec), `AddAppender()` modifies it (rare).

```java
// Java: CopyOnWriteArrayList
private final List<IAppender> appenders = new CopyOnWriteArrayList<>();
// Writes copy the array. Iterators see a snapshot. Reads are lock-free.
```

```csharp
// C#: ImmutableList + ImmutableInterlocked
private ImmutableList<IAppender> _appenders = ImmutableList<IAppender>.Empty;

public Logger AddAppender(IAppender appender) {
    ImmutableInterlocked.Update(ref _appenders, list => list.Add(appender));
    return this;
}

private void Log(LogMessage msg) {
    foreach (var appender in _appenders)  // reads volatile reference, no lock
        appender.Append(msg);
}
```

**Why not `lock`?** Serializes ALL logging. Under high throughput = bottleneck.
**Why not `ReaderWriterLockSlim`?** Still has overhead per read (enter/exit lock).
**Copy-on-Write:** Zero overhead on the read path. Write pays the copy cost — acceptable for rare writes.

---

## 15. Concurrency Toolkit Summary

```
Structure                  Usage                             Problems
---------------------------------------------------------------------------
ConcurrentHashMap          Registries, caches                ALL
AtomicLong/AtomicInteger   Lock-free counters, CAS states    URL, TaskScheduler
CAS (compareAndSet)        Status transitions, in-degree     TaskScheduler
synchronized (private lock) DAG adjacency list mutations     TaskScheduler
CopyOnWriteArrayList       Observer/appender lists           Logging, TaskScheduler
ImmutableList + CAS swap   Hot-path read collections         Logging (C#)
BlockingQueue              Producer-consumer queues           Logging, TaskScheduler
volatile                   Shutdown flags, min log level      Logging, TaskScheduler
putIfAbsent                Lazy per-key creation              RateLimiter, FileSystem
ThreadLocalRandom          Contention-free random gen         URLShortener
```

---

## 16. Version Progression Pattern

```
URLShortener:   Single version. Three pluggable strategies already built-in.

LoggingFramework:
  V1: Sync logging, Strategy (formatter+appender), Singleton, Template Method, CoW appender list
  V2: + AsyncLogger Decorator (producer-consumer batching), AsyncAppender (per-appender async)

RateLimiter:
  V1: Same algorithm for everyone, hardcoded params, Factory with enum switch
  V2: + ClientIdentity, RateLimitRule config object, RuleStore (tier-based lookup), cycle-based TokenBucket

InMemoryFileSystem:
  V1: Facade with makeDirectory/touch/cat, absolute paths only, ConcurrentHashMap
  V2: + Shell + Command Pattern (7 commands), Strategy (ListingStrategy), relative paths, cd/pwd/ls/echo

TaskScheduler:
  V1: Manual thread pool + LinkedBlockingQueue, Kahn's DAG, CAS transitions, BFS propagation
  V2: ExecutorService replaces manual threads, ScheduledExecutorService replaces scheduler loop,
      Future tracking for external callers. Same business logic.
```

---

## 17. Cross-Problem Pattern Matrix

```
                    URLShortener  Logging  RateLimiter  FileSystem  TaskScheduler
Strategy               Y           Y          Y           Y(V2)        -
Factory                -           -          Y           -            -
Composite              -           -          -           Y            -
Command                -           -          -           Y(V2)        -
Decorator              -           Y(async)   -           -            -
Producer-Consumer      -           Y          -           -            Y
Singleton              -           Y          -           -            -
Template Method        -           Y(base)    -           -            -
Observer               -           -          -           -            Y
CAS state machine      -           -          -           -            Y
Kahn's algorithm       -           -          -           -            Y
BFS propagation        -           -          -           -            Y
Lazy eviction          Y           -          -           -            -
Copy-on-Write          -           Y          -           -            Y
```

---

## 18. Interview Approach (5-minute plan)

```
1. Identify the system type:
   - "Shorten URLs"          → Strategy (3 generators), ConcurrentHashMap, dedup, TTL
   - "Rate limit requests"   → 5 algorithms, Strategy, per-client cache, CAS per limiter
   - "Logging framework"     → Singleton, Strategy, Decorator (async), Producer-Consumer
   - "In-memory file system" → Composite (tree), Command (shell), path resolution
   - "Task scheduler"        → DAG (Kahn's), CAS state machine, Producer-Consumer, BFS failure

2. Start with the core abstraction:
   - URLShortener: CodeGenerator interface + Base62 encoding
   - RateLimiter: RateLimitStrategy interface + explain Token Bucket
   - Logging: ILogger + IAppender + IFormatter + Logger that ties them together
   - FileSystem: Node → Directory/File (Composite) + FileSystem facade
   - TaskScheduler: ScheduledTask with AtomicInteger status + Scheduler with queue

3. Add patterns as the interviewer probes:
   - "Make it async"           → Decorator (AsyncLogger wraps Logger)
   - "Different algorithms"    → Strategy (swappable via interface)
   - "Add a new shell command" → Command (new class + one registration line)
   - "Dependencies between tasks" → Kahn's (in-degree, decrement on completion)
   - "Handle failures"        → BFS propagation through DAG edges

4. Concurrency (the follow-up they always ask):
   - Per-client isolation     → ConcurrentHashMap + putIfAbsent for lazy creation
   - Lock-free transitions    → AtomicInteger.compareAndSet (only one thread wins)
   - Hot read paths           → CopyOnWriteArrayList / ImmutableList (zero-lock reads)
   - Async processing         → BlockingQueue + dedicated consumer thread(s)

5. Version evolution (shows depth):
   V1: correct, synchronous, simple Strategy
   V2: add async (Decorator), richer config (Rule objects), thread-safe collections
```
