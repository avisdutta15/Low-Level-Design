package com.lld.taskmanagementsystemv2.entities;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Timestamped record of a change on a task.
// Immutable after creation.
public class ActivityLog {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final LocalDateTime timestamp;
    private final String description;

    public ActivityLog(String description) {
        this.timestamp = LocalDateTime.now();
        this.description = description;
    }

    public LocalDateTime getTimestamp() { return timestamp; }
    public String getDescription() { return description; }

    @Override
    public String toString() {
        return "[" + timestamp.format(FMT) + "] " + description;
    }
}
