# Logging Framework V1 -- LLD (Synchronous)

## What V1 Covers

V1 is the synchronous foundation. All log calls block until all appenders finish writing.
V2 adds: AsyncLogger (Decorator on LoggerInterface) + AsyncAppender (Decorator on Appender).

## Entities

- **LogLevel**: DEBUG, INFO, WARN, ERROR, FATAL (ordered by severity)
- **LogMessage**: timestamp + level + message + optional exception
- **LoggerInterface**: contract for all loggers (enables Decorator in V2)
- **Logger**: synchronous, holds appenders + minimum level, CopyOnWriteArrayList for thread-safe iteration
- **LoggerManager**: singleton registry of named loggers (static holder idiom)
- **Formatter / TextFormatter**: Strategy for message formatting
- **Appender / AppenderBase / ConsoleAppender / FileAppender**: Strategy for output destinations

## Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Singleton** | LoggerManager | Single global registry of named loggers |
| **Strategy** | Formatter, Appender | Interchangeable formatting and output destinations |
| **Template Method** | AppenderBase | formatMessage() is shared, append() is abstract for subclasses |
| **Fluent Builder** | Logger.addAppender().setMinimumLevel() | Chained configuration |
| **Copy-on-Write** | CopyOnWriteArrayList for appenders | Thread-safe iteration on hot path, rare writes |

## Thread Safety

| Component | Mechanism | Why |
|-----------|-----------|-----|
| Logger._appenders | CopyOnWriteArrayList | Zero-cost reads on hot path. Writes (addAppender) copy the list. |
| Logger._minimumLogLevel | volatile | Visible across threads without lock |
| LoggerManager._loggers | ConcurrentHashMap | Thread-safe named logger registry |

## Project Structure

```
loggingframework/
|-- core/
|   |-- LogLevel.java
|   |-- LogMessage.java
|   |-- LoggerInterface.java
|   |-- Logger.java
|   +-- LoggerManager.java
|-- appenders/
|   |-- Appender.java
|   |-- AppenderBase.java
|   |-- ConsoleAppender.java
|   +-- FileAppender.java
|-- formatters/
|   |-- Formatter.java
|   +-- TextFormatter.java
+-- Main.java
```