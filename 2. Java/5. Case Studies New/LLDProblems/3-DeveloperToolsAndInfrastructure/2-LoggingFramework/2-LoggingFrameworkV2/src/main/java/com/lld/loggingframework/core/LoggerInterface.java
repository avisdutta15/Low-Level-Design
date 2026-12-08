package com.lld.loggingframework.core;

// Contract every logger must implement.
// Key to the Decorator pattern -- both Logger and AsyncLogger implement this.
public interface LoggerInterface {
    void debug(String message, Exception ex);
    void info(String message, Exception ex);
    void warn(String message, Exception ex);
    void error(String message, Exception ex);
    void fatal(String message, Exception ex);

    // Convenience defaults (no exception)
    default void debug(String message) { debug(message, null); }
    default void info(String message)  { info(message, null); }
    default void warn(String message)  { warn(message, null); }
    default void error(String message) { error(message, null); }
    default void fatal(String message) { fatal(message, null); }
}
