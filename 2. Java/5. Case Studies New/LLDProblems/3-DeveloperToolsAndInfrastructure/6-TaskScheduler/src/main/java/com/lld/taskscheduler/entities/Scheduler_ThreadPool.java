package com.lld.taskscheduler.entities;

import com.lld.taskscheduler.observer.TaskObserver;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Scheduler_ThreadPool -- same logic as Scheduler.java but replaces:
 *   - Raw Thread[] workers          > ExecutorService (fixed thread pool)
 *   - Raw Thread scheduler loop     > ScheduledExecutorService (periodic poll)
 *   - Manual queue + take()         > executor.submit() with Callable<Void> + Future tracking
 *   - Manual interrupt/join         > executor.shutdownNow() + awaitTermination()
 *
 * What stays the same:
 *   - Kahn's algorithm (in-degree tracking with AtomicInteger)
 *   - CAS status transitions (AtomicInteger.compareAndSet)
 *   - BFS failure propagation
 *   - Recurring tasks (re-register after completion)
 *   - Observer pattern
 *
 * Comparison with Scheduler.java:
 *   Scheduler.java                          Scheduler_ThreadPool.java
 *      
 *   Thread[] workers + workerLoop()      >  ExecutorService workerPool + submitToPool()
 *   LinkedBlockingQueue + queue.take()   >  executor's internal queue (hidden)
 *   raw Thread schedulerLoop             >  ScheduledExecutorService.scheduleAtFixedRate(schedulerLoop)
 *   enqueue(task) > queue.add()          >  submitToPool(task) > workerPool.submit(Callable)
 *   no Future                            >  Future<Void> per task (getFuture() API)
 *   manual interrupt + join              >  executor.shutdown() + awaitTermination()
 *
 * Key difference: tasks return a Future<Void> that callers can use to check
 * completion, get exceptions, or cancel externally.
 */
public class Scheduler_ThreadPool {

    // Thread-safe task registry
    private final ConcurrentHashMap<String, ScheduledTask> taskRepo = new ConcurrentHashMap<>();

    // Future tracking -- lets callers wait on or cancel tasks
    private final ConcurrentHashMap<String, Future<Void>> futureRepo = new ConcurrentHashMap<>();

    // Worker pool -- replaces raw Thread[] + LinkedBlockingQueue
    // ExecutorService owns the internal queue and the take-from-queue-and-run loop
    private final ExecutorService workerPool;

    // Scheduler loop -- replaces raw Thread + while(true) + sleep(100)
    private final ScheduledExecutorService schedulerExecutor;

    private final CopyOnWriteArrayList<TaskObserver> observers = new CopyOnWriteArrayList<>();

    // Kahn's graph -- all mutations protected by graphLock
    private final HashMap<String, List<String>> adjList = new HashMap<>();
    private final Object graphLock = new Object();

    public Scheduler_ThreadPool(int workerCount) {
        // Fixed thread pool with named threads -- replaces Thread[] + workerLoop()
        workerPool = Executors.newFixedThreadPool(workerCount, new ThreadFactory() {
            private final AtomicInteger counter = new AtomicInteger(0);
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "Worker-" + counter.getAndIncrement());
                t.setDaemon(true);
                return t;
            }
        });

        // Single-thread scheduled executor -- replaces raw Thread + while/sleep
        schedulerExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "SchedulerLoop");
            t.setDaemon(true);
            return t;
        });

        // schedulerLoop runs every 100ms -- same as the original while(true) { sleep(100); scan; }
        schedulerExecutor.scheduleAtFixedRate(this::schedulerLoop, 100, 100, TimeUnit.MILLISECONDS);
    }

    public void registerObserver(TaskObserver observer) {
        observers.add(observer);
    }

    //  Public API 

    public void schedule(String id, String name, Runnable action,
                         long atMs, long intervalMs, List<String> parentTaskIds) {
        register(id, name, action, atMs, intervalMs, parentTaskIds);
    }

    public void schedule(String id, String name, Runnable action) {
        schedule(id, name, action, System.currentTimeMillis(), 0, null);
    }

    public void schedule(String id, String name, Runnable action, long atMs) {
        schedule(id, name, action, atMs, 0, null);
    }

    public void schedule(String id, String name, Runnable action, List<String> parentTaskIds) {
        schedule(id, name, action, System.currentTimeMillis(), 0, parentTaskIds);
    }

    public void scheduleRecurring(String id, String name, Runnable action, long intervalMs) {
        schedule(id, name, action, System.currentTimeMillis(), intervalMs, null);
    }

    /**
     * Get the Future for a task -- lets callers:
     *   future.get()           -- block until task completes
     *   future.get(timeout)    -- block with timeout
     *   future.isDone()        -- check if complete
     *   future.cancel(true)    -- attempt cancellation
     */
    public Future<Void> getFuture(String taskId) {
        return futureRepo.get(taskId);
    }

    public boolean cancelTask(String id) {
        ScheduledTask task = taskRepo.get(id);
        if (task == null) return false;

        if (task.tryTransition(TaskStatus.PENDING, TaskStatus.CANCELLED) ||
            task.tryTransition(TaskStatus.ENQUEUED, TaskStatus.CANCELLED)) {
            task.cancel();

            // Also cancel the Future if it exists
            Future<Void> future = futureRepo.get(id);
            if (future != null) {
                future.cancel(false); // don't interrupt if already running
            }

            notify(new TaskEvent(task.getId(), task.getName(),
                    EventType.CANCELLED, System.currentTimeMillis()));
            propagateFailed(id);
            return true;
        }
        return false;
    }

    // Replaces manual interrupt/join with executor lifecycle management
    public void shutdown() {
        // 1. Stop the scheduling loop
        schedulerExecutor.shutdown();

        // 2. Stop accepting new tasks, let running ones finish
        workerPool.shutdown();

        try {
            // 3. Wait for running tasks to complete (10s timeout)
            if (!workerPool.awaitTermination(10, TimeUnit.SECONDS)) {
                workerPool.shutdownNow();
            }
        } catch (InterruptedException e) {
            workerPool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    //  Kahn's Algorithm 
    // Identical to Scheduler.java -- no changes

    private void register(String id, String name, Runnable action,
                          long atMs, long intervalMs, List<String> parentTaskIds) {
        ScheduledTask task = new ScheduledTask(id, name, action, atMs, intervalMs, parentTaskIds);

        if (taskRepo.putIfAbsent(task.getId(), task) != null) {
            throw new IllegalArgumentException("Duplicate task id: " + task.getId());
        }

        synchronized (graphLock) {
            adjList.putIfAbsent(task.getId(), new ArrayList<>());

            if (task.getParentTaskIds().isEmpty()) {
                task.getRemainingParents().set(0);
            } else {
                int inDegree = 0;
                for (String parentId : task.getParentTaskIds()) {
                    adjList.putIfAbsent(parentId, new ArrayList<>());
                    adjList.get(parentId).add(task.getId());

                    ScheduledTask parent = taskRepo.get(parentId);
                    if (parent == null) {
                        inDegree++;
                    } else if (parent.getStatus() != TaskStatus.COMPLETED) {
                        inDegree++;
                    }
                }
                task.getRemainingParents().set(inDegree);
            }
        }

        // If ready now > submit to executor (replaces enqueue > queue.add)
        long now = System.currentTimeMillis();
        if (task.getRemainingParents().get() == 0 && now >= task.getScheduledTimeMs()) {
            if (task.tryTransition(TaskStatus.PENDING, TaskStatus.ENQUEUED)) {
                submitToPool(task);
            }
        }
    }

    //  submitToPool -- replaces enqueue() + workerLoop() 
    //
    // In Scheduler.java:
    //   enqueue(task)  > puts task into LinkedBlockingQueue
    //   workerLoop()   > while(true) { queue.take(); CAS; run; notify; }
    //
    // Here:
    //   submitToPool(task) > hands task to ExecutorService as a Callable<Void>
    //   The lambda IS the body of one iteration of the old workerLoop
    //   The loop itself is gone -- ExecutorService owns it internally
    //   Returns a Future<Void> for external tracking

    private void submitToPool(ScheduledTask task) {
        if (workerPool.isShutdown()) return;

        Future<Void> future = workerPool.submit(() -> executeTask(task));
        futureRepo.put(task.getId(), future);
    }

    //  executeTask -- one iteration of the old workerLoop, now a named method 
    // This is the body that runs on a worker thread when the executor picks up the task.
    // Return type is Void (not void) so it satisfies Callable<Void> via method reference.

    private Void executeTask(ScheduledTask task) {
        // Cancelled while waiting in executor's internal queue -- skip
        if (task.isCancelled()) return null;

        // CAS: ENQUEUED > RUNNING -- only ONE worker wins per task
        if (!task.tryTransition(TaskStatus.ENQUEUED, TaskStatus.RUNNING)) return null;

        notify(new TaskEvent(task.getId(), task.getName(),
                EventType.STARTED, System.currentTimeMillis()));
        try {
            task.getAction().run();

            task.tryTransition(TaskStatus.RUNNING, TaskStatus.COMPLETED);
            notify(new TaskEvent(task.getId(), task.getName(),
                    EventType.COMPLETED, System.currentTimeMillis()));
            onCompleted(task.getId()); // Kahn's: unlock children

            // Reschedule recurring tasks
            if (task.isRecurring() && !task.isCancelled()) {
                long nextRunMs = System.currentTimeMillis() + task.getRecurrenceIntervalMs();
                register(task.getId() + "_" + System.nanoTime(),
                        task.getName(), task.getAction(),
                        nextRunMs, task.getRecurrenceIntervalMs(), null);
            }
        } catch (Exception ex) {
            task.tryTransition(TaskStatus.RUNNING, TaskStatus.FAILED);
            notify(new TaskEvent(task.getId(), task.getName(),
                    EventType.FAILED, System.currentTimeMillis(), ex));
            propagateFailed(task.getId());
        }
        return null;
    }

    //  Kahn's onCompleted -- identical to Scheduler.java 
    // Only difference: calls submitToPool(child) instead of enqueue(child)

    private void onCompleted(String taskId) {
        List<String> children;
        synchronized (graphLock) {
            children = adjList.get(taskId);
            if (children == null) return;
            children = new ArrayList<>(children);
        }

        for (String childId : children) {
            ScheduledTask child = taskRepo.get(childId);
            if (child == null) continue;

            if (child.getRemainingParents().decrementAndGet() == 0) {
                long now = System.currentTimeMillis();
                if (now >= child.getScheduledTimeMs()) {
                    if (child.tryTransition(TaskStatus.PENDING, TaskStatus.ENQUEUED)) {
                        submitToPool(child);
                    }
                }
            }
        }
    }

    //  BFS failure propagation -- identical to Scheduler.java 

    private void propagateFailed(String taskId) {
        synchronized (graphLock) {
            Queue<String> bfsQueue = new LinkedList<>();
            bfsQueue.add(taskId);

            while (!bfsQueue.isEmpty()) {
                String current = bfsQueue.poll();
                List<String> children = adjList.get(current);
                if (children == null) continue;

                for (String childId : children) {
                    ScheduledTask child = taskRepo.get(childId);
                    if (child == null) continue;

                    if (child.tryTransition(TaskStatus.PENDING, TaskStatus.FAILED) ||
                        child.tryTransition(TaskStatus.ENQUEUED, TaskStatus.FAILED)) {
                        notify(new TaskEvent(child.getId(), child.getName(),
                                EventType.FAILED, System.currentTimeMillis(),
                                new Exception("Dependency failed")));
                        bfsQueue.add(childId);
                    }
                }
            }
        }
    }

    //  Scheduler Loop 
    // Same logic as Scheduler.java's schedulerLoop(), but:
    //   - No while(true) or sleep(100) -- ScheduledExecutorService handles the timing
    //   - Calls submitToPool() instead of enqueue()
    //   - This method is ONE iteration; the executor calls it every 100ms

    private void schedulerLoop() {
        long now = System.currentTimeMillis();
        for (ScheduledTask task : taskRepo.values()) {
            if (task.getStatus() != TaskStatus.PENDING) continue;
            if (task.getRemainingParents().get() > 0) continue;
            if (now < task.getScheduledTimeMs()) continue;

            if (task.tryTransition(TaskStatus.PENDING, TaskStatus.ENQUEUED)) {
                submitToPool(task);
            }
        }
    }

    private void notify(TaskEvent event) {
        for (TaskObserver o : observers) {
            try {
                o.onEvent(event);
            } catch (Exception ignored) {
            }
        }
    }
}
