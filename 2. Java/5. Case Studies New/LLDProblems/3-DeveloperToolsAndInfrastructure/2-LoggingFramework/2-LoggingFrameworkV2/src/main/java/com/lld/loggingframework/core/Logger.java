package com.lld.loggingframework.core;

import com.lld.loggingframework.appenders.Appender;

import java.util.concurrent.CopyOnWriteArrayList;

// Core synchronous logger. Holds appenders + minimum log level.
// Copy-on-Write for thread-safe appender iteration.
// Java uses CopyOnWriteArrayList (C# used ImmutableList + ImmutableInterlocked).
public class Logger implements LoggerInterface {
    private final CopyOnWriteArrayList<Appender> appenders = new CopyOnWriteArrayList<>();
    private volatile LogLevel minimumLogLevel;

    public Logger(LogLevel minimumLogLevel) {
        this.minimumLogLevel = minimumLogLevel;
    }

    public Logger() {
        this(LogLevel.DEBUG);
    }

    // Fluent API for configuration
    public Logger addAppender(Appender appender) {
        appenders.add(appender);
        return this;
    }

    public Logger setMinimumLevel(LogLevel level) {
        this.minimumLogLevel = level;
        return this;
    }

    // Core logging: filter by level, dispatch to all appenders
    private void log(LogMessage message) {
        if (message.getLevel().ordinal() < minimumLogLevel.ordinal()) return;

        // CopyOnWriteArrayList: snapshot semantics built-in.
        // Safe to iterate while another thread calls addAppender().
        for (Appender appender : appenders) {
            appender.append(message);
        }
    }

    @Override
    public void debug(String message, Exception ex) { log(new LogMessage(LogLevel.DEBUG, message, ex)); }
    @Override
    public void info(String message, Exception ex)  { log(new LogMessage(LogLevel.INFO, message, ex)); }
    @Override
    public void warn(String message, Exception ex)  { log(new LogMessage(LogLevel.WARN, message, ex)); }
    @Override
    public void error(String message, Exception ex) { log(new LogMessage(LogLevel.ERROR, message, ex)); }
    @Override
    public void fatal(String message, Exception ex) { log(new LogMessage(LogLevel.FATAL, message, ex)); }
}
