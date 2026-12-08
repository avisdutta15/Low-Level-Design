package com.lld.parkinglot.observer;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Wraps any ParkingObserver to make it async with ordering guarantee.
 * Uses a single-thread executor so events are processed in FIFO order
 * without blocking the caller (park/unpark thread).
 */
public class AsyncParkingObserver implements ParkingObserver {
    private final ParkingObserver delegate;
    private final ExecutorService executor;

    public AsyncParkingObserver(ParkingObserver delegate) {
        this.delegate = delegate;
        this.executor = Executors.newSingleThreadExecutor();
    }

    @Override
    public void onEvent(ParkingEvent event) {
        executor.submit(() -> delegate.onEvent(event));
    }

    public void shutdown() {
        executor.shutdown();
    }
}
