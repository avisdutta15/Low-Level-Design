package com.lld.loggingframework.core;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Value object representing a single log entry.
// Timestamp captured at creation time (not flush time).
public class LogMessage {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private final LocalDateTime timestamp;
    private final LogLevel level;
    private final String message;
    private final Exception exception;  // nullable

    public LogMessage(LogLevel level, String message, Exception exception) {
        this.timestamp = LocalDateTime.now();
        this.level = level;
        this.message = message;
        this.exception = exception;
    }

    public LogMessage(LogLevel level, String message) {
        this(level, message, null);
    }

    public LocalDateTime getTimestamp() { return timestamp; }
    public LogLevel getLevel() { return level; }
    public String getMessage() { return message; }
    public Exception getException() { return exception; }

    @Override
    public String toString() {
        return "[" + timestamp.format(FMT) + "] [" + level + "] " + message;
    }
}
