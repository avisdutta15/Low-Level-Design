package com.lld.taskscheduler.entities;

public class TaskEvent {
    private final String taskId;
    private final String taskName;
    private final EventType eventType;
    private final long timestampMs;    // epoch millis
    private final Exception exception; // nullable

    public TaskEvent(String taskId, String taskName, EventType eventType,
                     long timestampMs, Exception exception) {
        this.taskId = taskId;
        this.taskName = taskName;
        this.eventType = eventType;
        this.timestampMs = timestampMs;
        this.exception = exception;
    }

    public TaskEvent(String taskId, String taskName, EventType eventType, long timestampMs) {
        this(taskId, taskName, eventType, timestampMs, null);
    }

    public String getTaskId() { return taskId; }
    public String getTaskName() { return taskName; }
    public EventType getEventType() { return eventType; }
    public long getTimestampMs() { return timestampMs; }
    public Exception getException() { return exception; }
}
