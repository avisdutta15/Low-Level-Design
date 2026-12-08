package com.lld.taskscheduler.entities;

import com.lld.taskscheduler.observer.TaskObserver;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Efficient Task Scheduler -- fixes all 7 issues from the original Scheduler:
 *
 * 1. Recurring task cleanup     -- old completed recurrences removed from taskRepo + adjList
 * 2. Register/onCompleted race  -- enqueue check moved inside graphLock
 * 3. No polling                 -- DelayQueue replaces scheduler loop + LinkedBlockingQueue
 * 4. Cycle detection            -- DFS at registration time
 * 5. propagateFailed lock scope -- collect under lock, notify outside
 * 6. Bounded taskRepo           -- terminal tasks cleaned up eagerly after children are notified
 * 7. Shutdown safety            -- drain remaining queue items and mark them CANCELLED
 */
public class Scheduler_Efficient {

    // Thread-safe task registry
    private final ConcurrentHashMap<String, ScheduledTask> taskRepo = new ConcurrentHashMap<>();

    // DelayQueue -- workers block until the soonest task is due (no polling, no busy-wait)
    private final DelayQueue<DelayedTask> delayQueue = new DelayQueue<>();

    // Shutdown flag
    private volatile boolean shutdownRequested = false;

    private final CopyOnWriteArrayList<TaskObserver> observers = new CopyOnWriteArrayList<>();
    private final Thread[] workers;

    // Kahn's graph -- all mutations protected by graphLock
    private final HashMap<String, List<String>> adjList = new HashMap<>();
    private final Object graphLock = new Object();

    public Scheduler_Efficient(int workerCount) {
        workers = new Thread[workerCount];
        for (int i = 0; i < workerCount; i++) {
            Thread w = new Thread(this::workerLoop);
            w.setDaemon(true);
            w.setName("Worker-" + i);
            w.start();
            workers[i] = w;
        }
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

    public boolean cancelTask(String id) {
        ScheduledTask task = taskRepo.get(id);
        if (task == null) return false;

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

    // FIX #7: Drain remaining queue items on shutdown -- no silently lost tasks
    public void shutdown() {
        shutdownRequested = true;

        // Interrupt workers blocked on delayQueue.take()
        for (Thread w : workers) {
            w.interrupt();
        }

        // Drain any items still in the queue and mark them CANCELLED
        List<DelayedTask> remaining = new ArrayList<>();
        delayQueue.drainTo(remaining);
        for (DelayedTask dt : remaining) {
            ScheduledTask task = dt.getTask();
            if (task.tryTransition(TaskStatus.PENDING, TaskStatus.CANCELLED) ||
                task.tryTransition(TaskStatus.ENQUEUED, TaskStatus.CANCELLED)) {
                task.cancel();
                notify(new TaskEvent(task.getId(), task.getName(),
                        EventType.CANCELLED, System.currentTimeMillis()));
            }
        }

        // Wait for workers to finish current tasks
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

        // FIX #2: Enqueue check inside graphLock -- no race with onCompleted
        // FIX #4: Cycle detection at registration time
        synchronized (graphLock) {
            adjList.putIfAbsent(task.getId(), new ArrayList<>());

            if (task.getParentTaskIds().isEmpty()) {
                // Simple task -- no dependencies
                task.getRemainingParents().set(0);
            } else {
                // Task with dependencies -- detect cycles then count in-degree
                detectCycle(task.getId(), task.getParentTaskIds());

                int inDegree = 0;
                for (String parentId : task.getParentTaskIds()) {
                    adjList.putIfAbsent(parentId, new ArrayList<>());
                    adjList.get(parentId).add(task.getId());

                    ScheduledTask parent = taskRepo.get(parentId);
                    if (parent == null) {
                        // Parent not registered yet -- assume it will be. Block until it completes.
                        inDegree++;
                    } else if (parent.getStatus() != TaskStatus.COMPLETED) {
                        // Parent exists but hasn't finished yet -- block
                        inDegree++;
                    }
                    // else: parent already completed -- don't block
                }
                task.getRemainingParents().set(inDegree);
            }

            // FIX #2: Check and enqueue inside the lock -- no gap for onCompleted to race
            if (task.getRemainingParents().get() == 0) {
                if (task.tryTransition(TaskStatus.PENDING, TaskStatus.ENQUEUED)) {
                    delayQueue.offer(new DelayedTask(task));
                }
            }
        }
    }

    // FIX #4: Walk parent chain upward -- if we reach the new task's ID, it's a cycle
    private void detectCycle(String newTaskId, List<String> parentTaskIds) {
        Set<String> visited = new HashSet<>();
        Queue<String> queue = new LinkedList<>(parentTaskIds);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            if (current.equals(newTaskId)) {
                throw new IllegalArgumentException("Cycle detected: task " + newTaskId
                        + " has a circular dependency");
            }
            if (!visited.add(current)) continue;

            // Walk further up: current's parents
            ScheduledTask currentTask = taskRepo.get(current);
            if (currentTask != null) {
                queue.addAll(currentTask.getParentTaskIds());
            }
        }
    }

    // Kahn's step: decrement in-degree of children; enqueue those that hit 0
    private void onCompleted(String taskId) {
        List<String> children;
        synchronized (graphLock) {
            children = adjList.get(taskId);
            if (children == null) return;
            children = new ArrayList<>(children); // copy under lock
        }

        for (String childId : children) {
            ScheduledTask child = taskRepo.get(childId);
            if (child == null) continue;

            if (child.getRemainingParents().decrementAndGet() == 0) {
                if (child.tryTransition(TaskStatus.PENDING, TaskStatus.ENQUEUED)) {
                    delayQueue.offer(new DelayedTask(child));
                }
            }
        }

        // FIX #6: Eagerly clean up the completed task if all children are past PENDING
        tryCleanup(taskId);
    }

    // FIX #5: Collect under lock, notify outside -- don't hold graphLock during observer calls
    private void propagateFailed(String taskId) {
        // Phase 1: BFS under lock -- collect all tasks to fail
        List<TaskEvent> failEvents = new ArrayList<>();
        List<String> failedIds = new ArrayList<>();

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
                        failEvents.add(new TaskEvent(child.getId(), child.getName(),
                                EventType.FAILED, System.currentTimeMillis(),
                                new Exception("Dependency failed")));
                        failedIds.add(childId);
                        bfsQueue.add(childId);
                    }
                }
            }
        }

        // Phase 2: Notify outside the lock
        for (TaskEvent event : failEvents) {
            notify(event);
        }

        // FIX #6: Clean up the failed tasks
        for (String failedId : failedIds) {
            tryCleanup(failedId);
        }
        tryCleanup(taskId);
    }

    // FIX #6: Remove a terminal task from taskRepo + adjList if safe
    // Safe = all children are no longer PENDING (they've been enqueued, completed, failed, or cancelled)
    private void tryCleanup(String taskId) {
        synchronized (graphLock) {
            List<String> children = adjList.get(taskId);
            if (children == null) return;

            // Check all children have moved past PENDING
            for (String childId : children) {
                ScheduledTask child = taskRepo.get(childId);
                if (child != null && child.getStatus() == TaskStatus.PENDING) {
                    return; // child still waiting -- can't clean up yet
                }
            }

            // All children are past PENDING -- safe to remove this node
            adjList.remove(taskId);
            taskRepo.remove(taskId);
        }
    }

    //  Worker Loop 
    // FIX #3: Workers take directly from DelayQueue -- no separate scheduler loop thread
    // DelayQueue.take() blocks until the soonest task's scheduledTimeMs has arrived

    private void workerLoop() {
        while (!shutdownRequested) {
            DelayedTask delayedTask;
            try {
                delayedTask = delayQueue.take(); // blocks until a task is due
            } catch (InterruptedException e) {
                break; // shutdown signal
            }

            ScheduledTask task = delayedTask.getTask();

            // Cancelled while waiting in queue -- skip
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

                // FIX #1: Reschedule recurring -- then remove the old entry
                if (task.isRecurring() && !task.isCancelled()) {
                    String oldId = task.getId();
                    long nextRunMs = System.currentTimeMillis() + task.getRecurrenceIntervalMs();
                    register(oldId + "_" + System.nanoTime(),
                            task.getName(), task.getAction(),
                            nextRunMs, task.getRecurrenceIntervalMs(), null);

                    // Clean up old completed recurrence
                    synchronized (graphLock) {
                        adjList.remove(oldId);
                    }
                    taskRepo.remove(oldId);
                }
            } catch (Exception ex) {
                task.tryTransition(TaskStatus.RUNNING, TaskStatus.FAILED);
                notify(new TaskEvent(task.getId(), task.getName(),
                        EventType.FAILED, System.currentTimeMillis(), ex));
                propagateFailed(task.getId());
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

    //  DelayedTask wrapper 
    // Wraps ScheduledTask for use with DelayQueue (implements Delayed)

    private static class DelayedTask implements Delayed {
        private final ScheduledTask task;

        DelayedTask(ScheduledTask task) {
            this.task = task;
        }

        ScheduledTask getTask() { return task; }

        @Override
        public long getDelay(java.util.concurrent.TimeUnit unit) {
            long delayMs = task.getScheduledTimeMs() - System.currentTimeMillis();
            return unit.convert(delayMs, TimeUnit.MILLISECONDS);
        }

        @Override
        public int compareTo(Delayed other) {
            long diff = this.getDelay(TimeUnit.MILLISECONDS) - other.getDelay(TimeUnit.MILLISECONDS);
            return Long.compare(diff, 0);
        }
    }
}
