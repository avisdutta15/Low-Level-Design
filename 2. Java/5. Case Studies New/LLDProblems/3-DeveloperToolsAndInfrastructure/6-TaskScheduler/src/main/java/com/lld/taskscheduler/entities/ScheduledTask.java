package com.lld.taskscheduler.entities;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

// CAS-based status transitions -- only one thread wins any given transition
// Kahn's in-degree counter -- decremented atomically when parent completes
public class ScheduledTask {
    private final String id;
    private final String name;
    private final Runnable action;
    private final long scheduledTimeMs;        // absolute epoch millis -- when to run
    private final long recurrenceIntervalMs;   // 0 = one-shot, >0 = recurring interval in ms
    private final List<String> parentTaskIds;

    // CAS status: only one thread can win any transition
    private final AtomicInteger status = new AtomicInteger(TaskStatus.PENDING.ordinal());

    // Kahn's in-degree -- decremented atomically by parent completions
    private final AtomicInteger remainingParents = new AtomicInteger(0);

    // Per-task cancellation flag -- volatile so workers see it immediately
    private volatile boolean cancelled = false;

    public ScheduledTask(String id, String name, Runnable action,
                         long scheduledTimeMs, long recurrenceIntervalMs,
                         List<String> parentTaskIds) {
        this.id = id;
        this.name = name;
        this.action = action;
        this.scheduledTimeMs = scheduledTimeMs;
        this.recurrenceIntervalMs = recurrenceIntervalMs;
        this.parentTaskIds = (parentTaskIds != null) ? parentTaskIds : new ArrayList<>();
    }

    // CAS: only ONE thread can win any given transition
    public boolean tryTransition(TaskStatus from, TaskStatus to) {
        return status.compareAndSet(from.ordinal(), to.ordinal());
    }

    public TaskStatus getStatus() { return TaskStatus.values()[status.get()]; }
    public String getId() { return id; }
    public String getName() { return name; }
    public Runnable getAction() { return action; }
    public long getScheduledTimeMs() { return scheduledTimeMs; }
    public long getRecurrenceIntervalMs() { return recurrenceIntervalMs; }
    public boolean isRecurring() { return recurrenceIntervalMs > 0; }
    public List<String> getParentTaskIds() { return parentTaskIds; }
    public AtomicInteger getRemainingParents() { return remainingParents; }
    public boolean isCancelled() { return cancelled; }
    public void cancel() { this.cancelled = true; }
}
