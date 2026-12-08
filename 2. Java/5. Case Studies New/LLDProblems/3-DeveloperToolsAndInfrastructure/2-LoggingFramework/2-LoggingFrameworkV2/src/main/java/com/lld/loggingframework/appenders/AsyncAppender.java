package com.lld.loggingframework.appenders;

import com.lld.loggingframework.core.LogMessage;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

// Per-appender async decorator. Each AsyncAppender gets its own queue + consumer thread.
// A slow appender can't block a fast one.
// Same pattern as AsyncLogger but at the appender level.
public class AsyncAppender implements Appender, AutoCloseable {
    private final Appender inner;
    private final LinkedBlockingQueue<LogMessage> queue;
    private final Thread consumerThread;
    private final int batchSize;
    private final long flushIntervalMs;
    private volatile boolean addingCompleted = false;

    public AsyncAppender(Appender inner, int batchSize, int flushIntervalMs, int boundedCapacity) {
        this.inner = inner;
        this.batchSize = batchSize;
        this.flushIntervalMs = flushIntervalMs;
        this.queue = new LinkedBlockingQueue<>(boundedCapacity);

        consumerThread = new Thread(this::processQueue);
        consumerThread.setDaemon(true);
        consumerThread.setName("AsyncAppender-" + inner.getClass().getSimpleName());
        consumerThread.start();
    }

    public AsyncAppender(Appender inner) {
        this(inner, 10, 1000, 10000);
    }

    // Producer: just enqueue, return immediately to the logger
    @Override
    public void append(LogMessage message) {
        if (addingCompleted) return;
        try {
            queue.put(message);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Consumer: batch-drain with timeout, same pattern as AsyncLogger
    private void processQueue() {
        List<LogMessage> batch = new ArrayList<>(batchSize);

        while (!addingCompleted || !queue.isEmpty()) {
            batch.clear();
            try {
                LogMessage first = queue.poll(flushIntervalMs, TimeUnit.MILLISECONDS);
                if (first != null) {
                    batch.add(first);
                    while (batch.size() < batchSize) {
                        LogMessage next = queue.poll();
                        if (next == null) break;
                        batch.add(next);
                    }
                }
            } catch (InterruptedException e) {
                break;
            }
            flushBatch(batch);
        }

        // Final drain
        LogMessage remaining;
        while ((remaining = queue.poll()) != null) batch.add(remaining);
        flushBatch(batch);
    }

    private void flushBatch(List<LogMessage> batch) {
        for (LogMessage message : batch) {
            try { inner.append(message); }
            catch (Exception ignored) {}
        }
    }

    @Override
    public void close() {
        addingCompleted = true;
        try { consumerThread.join(); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
