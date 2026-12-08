package com.lld.loggingframework.core;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

// Decorator: wraps any LoggerInterface to add async, batched behavior.
// Producer-consumer pattern with a single background consumer thread.
// C# equivalent: BlockingCollection. Java: LinkedBlockingQueue + poison pill or flag.
//
// Design: same as the C# AsyncLogger -- enqueue on the calling thread,
// batch-drain on the consumer thread, flush via inner logger.
public class AsyncLogger implements LoggerInterface, AutoCloseable {
    private final LoggerInterface inner;
    private final LinkedBlockingQueue<LogMessage> queue;
    private final Thread consumerThread;
    private final int batchSize;
    private final long flushIntervalMs;
    private volatile boolean addingCompleted = false;

    public AsyncLogger(LoggerInterface inner, int batchSize, int flushIntervalMs, int boundedCapacity) {
        this.inner = inner;
        this.batchSize = batchSize;
        this.flushIntervalMs = flushIntervalMs;
        this.queue = new LinkedBlockingQueue<>(boundedCapacity);

        consumerThread = new Thread(this::processQueue);
        consumerThread.setDaemon(true);
        consumerThread.setName("AsyncLogger-Consumer");
        consumerThread.start();
    }

    public AsyncLogger(LoggerInterface inner) {
        this(inner, 10, 1000, 10000);
    }

    // Producer side: enqueue. Non-blocking for caller (unless queue full -- back-pressure).
    private void enqueue(LogMessage message) {
        if (addingCompleted) return;
        try {
            queue.put(message);  // blocks if queue is full (back-pressure)
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Consumer side: batch-drain with flush interval timeout
    private void processQueue() {
        List<LogMessage> batch = new ArrayList<>(batchSize);

        while (!addingCompleted || !queue.isEmpty()) {
            batch.clear();

            try {
                // Block for up to flushInterval waiting for the first item
                LogMessage first = queue.poll(flushIntervalMs, TimeUnit.MILLISECONDS);
                if (first != null) {
                    batch.add(first);
                    // Greedily drain up to batchSize without blocking
                    while (batch.size() < batchSize) {
                        LogMessage next = queue.poll();  // non-blocking
                        if (next == null) break;
                        batch.add(next);
                    }
                }
            } catch (InterruptedException e) {
                break;
            }

            flushBatch(batch);
        }

        // Final drain after close() signal
        LogMessage remaining;
        while ((remaining = queue.poll()) != null) {
            batch.add(remaining);
        }
        flushBatch(batch);
    }

    private void flushBatch(List<LogMessage> batch) {
        for (LogMessage message : batch) {
            try {
                switch (message.getLevel()) {
                    case DEBUG -> inner.debug(message.getMessage(), message.getException());
                    case INFO  -> inner.info(message.getMessage(), message.getException());
                    case WARN  -> inner.warn(message.getMessage(), message.getException());
                    case ERROR -> inner.error(message.getMessage(), message.getException());
                    case FATAL -> inner.fatal(message.getMessage(), message.getException());
                }
            } catch (Exception ignored) {
                // Swallow to keep consumer alive
            }
        }
    }

    @Override
    public void debug(String message, Exception ex) { enqueue(new LogMessage(LogLevel.DEBUG, message, ex)); }
    @Override
    public void info(String message, Exception ex)  { enqueue(new LogMessage(LogLevel.INFO, message, ex)); }
    @Override
    public void warn(String message, Exception ex)  { enqueue(new LogMessage(LogLevel.WARN, message, ex)); }
    @Override
    public void error(String message, Exception ex) { enqueue(new LogMessage(LogLevel.ERROR, message, ex)); }
    @Override
    public void fatal(String message, Exception ex) { enqueue(new LogMessage(LogLevel.FATAL, message, ex)); }

    // Graceful shutdown: signal no more items, wait for consumer to drain
    @Override
    public void close() {
        addingCompleted = true;
        try {
            consumerThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
