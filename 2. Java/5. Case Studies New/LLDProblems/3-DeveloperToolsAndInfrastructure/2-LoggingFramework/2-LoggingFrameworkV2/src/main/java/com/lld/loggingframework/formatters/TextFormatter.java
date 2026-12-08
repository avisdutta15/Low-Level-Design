package com.lld.loggingframework.formatters;

import com.lld.loggingframework.core.LogMessage;

import java.time.format.DateTimeFormatter;

// Human-readable text format:
// [2025-01-15 14:30:45.123] - [INFO] - [User logged in]
public class TextFormatter implements Formatter {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    @Override
    public String format(LogMessage message) {
        String base = "[" + message.getTimestamp().format(FMT) + "] - ["
                + message.getLevel() + "] - [" + message.getMessage() + "]";
        if (message.getException() != null) {
            base += " - [Exception: " + message.getException() + "]";
        }
        return base;
    }
}
