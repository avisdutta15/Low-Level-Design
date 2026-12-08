package com.lld.loggingframework;

import com.lld.loggingframework.appenders.*;
import com.lld.loggingframework.core.*;
import com.lld.loggingframework.formatters.*;

// V2: Synchronous + AsyncLogger (decorator) + AsyncAppender (per-appender)
public class Main {
    public static void main(String[] args) throws Exception {
        LoggerManager manager = LoggerManager.getInstance();

        // --- Example 1: Synchronous Logger ---
        System.out.println("=== Example 1: Synchronous Logger ===");
        System.out.println();

        Logger syncLogger = manager.getOrAddLogger("syncLogger");
        syncLogger.setMinimumLevel(LogLevel.INFO)
                  .addAppender(new ConsoleAppender(new TextFormatter()))
                  .addAppender(new FileAppender("./logs/sync", new TextFormatter()));

        syncLogger.debug("This is filtered out");
        syncLogger.info("Sync info message");
        syncLogger.warn("Sync warn message");
        syncLogger.error("Sync error message", new Exception("Sync error!"));

        // --- Example 2: AsyncLogger Decorator ---
        System.out.println();
        System.out.println("=== Example 2: AsyncLogger Decorator ===");
        System.out.println();

        Logger innerLogger = manager.getOrAddLogger("asyncLoggerInner");
        innerLogger.setMinimumLevel(LogLevel.INFO)
                   .addAppender(new ConsoleAppender(new TextFormatter()))
                   .addAppender(new FileAppender("./logs/async-logger", new TextFormatter()));

        try (AsyncLogger asyncLogger = new AsyncLogger(innerLogger, 5, 500, 10000)) {
            asyncLogger.debug("This is filtered out");
            asyncLogger.info("AsyncLogger info message");
            asyncLogger.warn("AsyncLogger warn message");
            asyncLogger.error("AsyncLogger error message", new Exception("Async error!"));
            asyncLogger.fatal("AsyncLogger fatal message");
        }  // close: drains queue, waits for consumer thread

        // --- Example 3: Per-Appender Async (AsyncAppender) ---
        System.out.println();
        System.out.println("=== Example 3: AsyncAppender (Per-Appender) ===");
        System.out.println();

        Logger perAppenderLogger = manager.getOrAddLogger("perAppenderLogger");
        try (AsyncAppender asyncConsole = new AsyncAppender(new ConsoleAppender(new TextFormatter()), 5, 500, 10000);
             AsyncAppender asyncFile = new AsyncAppender(new FileAppender("./logs/async-appender", new TextFormatter()), 5, 500, 10000)) {

            perAppenderLogger.setMinimumLevel(LogLevel.INFO)
                             .addAppender(asyncConsole)
                             .addAppender(asyncFile);

            perAppenderLogger.debug("This is filtered out");
            perAppenderLogger.info("AsyncAppender info message");
            perAppenderLogger.warn("AsyncAppender warn message");
            perAppenderLogger.error("AsyncAppender error message", new Exception("Per-appender error!"));
            perAppenderLogger.fatal("AsyncAppender fatal message");
        }  // each AsyncAppender drains its own queue on close

        System.out.println();
        System.out.println("Done. Check ./logs/ for log files.");
    }
}
