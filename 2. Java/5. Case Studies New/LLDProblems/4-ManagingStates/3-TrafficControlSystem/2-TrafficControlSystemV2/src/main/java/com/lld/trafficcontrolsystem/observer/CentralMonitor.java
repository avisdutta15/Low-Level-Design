package com.lld.trafficcontrolsystem.observer;

/**
 * Concrete observer -- logs every signal change to console.
 * consoleLock prevents interleaved output when multiple
 * intersection threads fire events concurrently.
 */
public class CentralMonitor implements TrafficObserver {
    private final Object consoleLock = new Object();

    @Override
    public void onSignalChanged(String intersectionId, String direction,
                                String oldState, String newState) {
        synchronized (consoleLock) {
            System.out.printf("[Monitor] %s | %s: %s -> %s%n",
                    intersectionId, direction, oldState, newState);
        }
    }
}