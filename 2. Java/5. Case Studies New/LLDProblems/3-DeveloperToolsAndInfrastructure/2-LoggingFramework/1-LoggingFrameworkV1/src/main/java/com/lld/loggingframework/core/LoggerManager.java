package com.lld.loggingframework.core;

import java.util.concurrent.ConcurrentHashMap;

// Singleton registry of named loggers.
// Java: enum singleton or double-checked locking. Here: static holder idiom.
public class LoggerManager {
    private static final LoggerManager INSTANCE = new LoggerManager();
    private final ConcurrentHashMap<String, Logger> loggers = new ConcurrentHashMap<>();

    private LoggerManager() {}

    public static LoggerManager getInstance() { return INSTANCE; }

    public Logger getOrAddLogger(String name) {
        return loggers.computeIfAbsent(name, k -> new Logger());
    }
}
