package com.lld.loggingframework;

import com.lld.loggingframework.appenders.*;
import com.lld.loggingframework.core.*;
import com.lld.loggingframework.formatters.*;

// V1: Synchronous Logger
// Log calls block until all appenders finish writing.
public class Main {
    public static void main(String[] args) throws Exception {
        LoggerManager manager = LoggerManager.getInstance();

        System.out.println("=== V1: Synchronous Logger ===");
        System.out.println();

        Logger logger = manager.getOrAddLogger("syncLogger");
        logger.setMinimumLevel(LogLevel.INFO)
              .addAppender(new ConsoleAppender(new TextFormatter()))
              .addAppender(new FileAppender("./logs/sync", new TextFormatter()));

        logger.debug("This is filtered out");  // below minimum
        logger.info("Sync info message");
        logger.warn("Sync warn message");
        logger.error("Sync error message", new Exception("Sync error!"));
        logger.fatal("Sync fatal message");

        System.out.println();
        System.out.println("Done. Check ./logs/sync/ for log file.");
    }
}
