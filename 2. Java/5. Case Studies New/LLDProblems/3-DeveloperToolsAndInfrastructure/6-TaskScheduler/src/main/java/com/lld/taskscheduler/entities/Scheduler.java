package com.lld.taskscheduler.entities;

import com.lld.taskscheduler.observer.TaskObserver;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;

// Multi-threaded Task Scheduler
// Worker thread pool -- consumers pull from BlockingQueue
// Scheduler loop thread -- polls pending tasks, enqueues time-ready ones
// Kahn's algorithm for DAG dependency resolution (in-degree tracking)
// CAS status transitions on tasks
// BFS failure propagation
// Recurring tasks -- re-register after completion
public class Scheduler {

    // Thread-safe task registry
    private final ConcurrentHashMap<String, ScheduledTask> taskRepo = new ConcurrentHashMap<>();

    // Producer-consumer work queue -- workers block here (no busy-wait)
    private final LinkedBlockingQueue<ScheduledTask> queue = new LinkedBlockingQueue<>();

    // Shutdown flag -- volatile so all threads see it immediately
    private volatile boolean shutdownRequested = false;
    // CompleteAdding equivalent -- stop accepting new tasks into queue
    private volatile boolean queueClosed = false;

    private final CopyOnWriteArrayList<TaskObserver> observers = new CopyOnWriteArrayList<>();
    private final Thread[] workers;

    // Kahn's graph -- all mutations protected by graphLock
    private final HashMap<String, List<String>> adjList = new HashMap<>();
    private final Object graphLock = new Object();

    // Division of responsibility:
    //   WorkerLoop -- owns execution lifecycle: start > run > complete/fail > reschedule
    //   SchedulerLoop -- owns time-based dispatch: is it time yet? > enqueue
    public Scheduler(int workerCount) {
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
        schedulerThread.setName("SchedulerLoop");
        schedulerThread.start();
    }

    public void registerObserver(TaskObserver observer) {
        observers.add(observer);
    }

    // Single entry point: atMs and parentTaskIds are optional; intervalMs > 0 makes it recurring
    public void schedule(String id, String name, Runnable action,
                         long atMs, long intervalMs, List<String> parentTaskIds) {
        register(id, name, action, atMs, intervalMs, parentTaskIds);
    }

    // Convenience overloads
    public void schedule(String id, String name, Runnable action) {
        schedule(id, name, action, System.currentTimeMillis(), 0, null);
    }

    public void schedule(String id, String name, Runnable action, long atMs) {
        schedule(id, name, action, atMs, 0, null);
    }

    public void schedule(String id, String name, Runnable action, List<String> parentTaskIds) {
        schedule(id, name, action, System.currentTimeMillis(), 0, parentTaskIds);
    }

    // scheduleRecurring: separate name avoids ambiguity with schedule(id, name, action, long atMs)
    public void scheduleRecurring(String id, String name, Runnable action, long intervalMs) {
        schedule(id, name, action, System.currentTimeMillis(), intervalMs, null);
    }

    public boolean cancelTask(String id) {
        ScheduledTask task = taskRepo.get(id);
        if (task == null) return false;

        // Try CAS: PENDING > CANCELLED or ENQUEUED > CANCELLED
        if (task.tryTransition(TaskStatus.PENDING, TaskStatus.CANCELLED) ||
            task.tryTransition(TaskStatus.ENQUEUED, TaskStatus.CANCELLED)) {
            task.cancel();
            notify(new TaskEvent(task.getId(), task.getName(),
                    EventType.CANCELLED, System.currentTimeMillis()));
            propagateFailed(id);
            return true;
        }
        return false;
    }

    public void shutdown() {
        queueClosed = true;        // no new items accepted
        shutdownRequested = true;  // signal loops to stop

        // Interrupt workers blocked on queue.take()
        for (Thread w : workers) {
            w.interrupt();
        }

        // Wait for workers to drain
        for (Thread w : workers) {
            try {
                w.join(10_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    //  Kahn's Algorithm 

    private void register(String id, String name, Runnable action,
                          long atMs, long intervalMs, List<String> parentTaskIds) {
        ScheduledTask task = new ScheduledTask(id, name, action, atMs, intervalMs, parentTaskIds);

        if (taskRepo.putIfAbsent(task.getId(), task) != null) {
            throw new IllegalArgumentException("Duplicate task id: " + task.getId());
        }

        synchronized (graphLock) {
            // Add this node to the adjacency list if it doesn't exist
            if (!adjList.containsKey(task.getId())) {
                adjList.put(task.getId(), new ArrayList<>());
            }

            if (task.getParentTaskIds().isEmpty()) {
                // Simple task -- no dependencies, in-degree = 0
                // Ready to run immediately (time permitting)
                task.getRemainingParents().set(0);
            } else {
                // Task with dependencies -- count incomplete parents
                int inDegree = 0;
                for (String parentId : task.getParentTaskIds()) {
                    // Ensure parent node exists in graph
                    if (!adjList.containsKey(parentId)) {
                        adjList.put(parentId, new ArrayList<>());
                    }
                    // Forward edge: parent > this task
                    adjList.get(parentId).add(task.getId());

                    // If parent is not yet completed, increment in-degree
                    ScheduledTask parent = taskRepo.get(parentId);
                    if (parent == null) {
                        // Parent not registered yet -- assume it will be. Block until it completes.
                        inDegree++;
                    } else if (parent.getStatus() != TaskStatus.COMPLETED) {
                        // Parent exists but hasn't finished yet -- block
                        inDegree++;
                    }
                    // else: parent already completed -- don't block (in-degree stays the same)
                }
                task.getRemainingParents().set(inDegree);
            }
        }

        // In-degree == 0 and scheduled time has arrived > enqueue immediately
        // Otherwise the scheduler loop will pick it up when the time comes
        long now = System.currentTimeMillis();
        if (task.getRemainingParents().get() == 0 && now >= task.getScheduledTimeMs()) {
            if (task.tryTransition(TaskStatus.PENDING, TaskStatus.ENQUEUED)) {
                enqueue(task);
            }
        }
    }

    // Kahn's step: decrement in-degree of children; enqueue those that hit 0
    private void onCompleted(String taskId) {
        List<String> children;
        synchronized (graphLock) {
            children = adjList.get(taskId);
            if (children == null) return;
            // Copy to avoid holding lock during enqueue
            children = new ArrayList<>(children);
        }

        for (String childId : children) {
            ScheduledTask child = taskRepo.get(childId);
            if (child == null) continue;

            // Atomic decrement -- safe when multiple parents complete concurrently
            if (child.getRemainingParents().decrementAndGet() == 0) {
                // If scheduled time has arrived, enqueue now; else scheduler loop handles it
                long now = System.currentTimeMillis();
                if (now >= child.getScheduledTimeMs()) {
                    if (child.tryTransition(TaskStatus.PENDING, TaskStatus.ENQUEUED)) {
                        enqueue(child);
                    }
                }
            }
        }
    }

    // BFS failure propagation: mark all transitive children as Failed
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

                    // TryTransition ensures each task is only failed once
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
    // Polls every 100ms; enqueues time-based tasks whose scheduled time has arrived

    private void schedulerLoop() {
        while (!shutdownRequested) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                break;
            }

            long now = System.currentTimeMillis();
            for (ScheduledTask task : taskRepo.values()) {
                // Task already scheduled or in-progress or completed
                if (task.getStatus() != TaskStatus.PENDING) continue;
                // Still waiting for parents to finish
                if (task.getRemainingParents().get() > 0) continue;
                // Not yet time
                if (now < task.getScheduledTimeMs()) continue;

                // CAS: PENDING > ENQUEUED -- only one thread wins
                if (task.tryTransition(TaskStatus.PENDING, TaskStatus.ENQUEUED)) {
                    enqueue(task);
                }
            }
        }
    }

    //  Worker Loop 

    private void workerLoop() {
        while (!shutdownRequested) {
            ScheduledTask task;
            try {
                task = queue.take(); // blocks until item available
            } catch (InterruptedException e) {
                break; // shutdown signal
            }

            // While in queue, someone cancelled it > skip
            if (task.isCancelled()) continue;

            // CAS: ENQUEUED > RUNNING -- only ONE worker wins per task
            if (!task.tryTransition(TaskStatus.ENQUEUED, TaskStatus.RUNNING)) continue;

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
        }
    }

    private void enqueue(ScheduledTask task) {
        if (!queueClosed) {
            queue.add(task);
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
