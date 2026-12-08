package com.lld.trafficcontrolsystem.entities;

import com.lld.trafficcontrolsystem.observer.TrafficObserver;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Central registry for all intersections.
 * Provides bulk start/stop and global observer registration.
 * Acts as a Facade -- the caller doesn't need to wire observers
 * or manage threads for each intersection individually.
 */
public class TrafficControlSystem {
    // ConcurrentHashMap: thread-safe registry for add/remove from any thread
    private final ConcurrentHashMap<String, Intersection> intersections = new ConcurrentHashMap<>();

    public Intersection registerIntersection(String id, SignalTimingConfig config) {
        Intersection intersection = new Intersection(id, config);
        intersections.put(id, intersection);
        System.out.println("[System] Registered intersection '" + id + "'");
        return intersection;
    }

    // Wire a single observer to every registered intersection
    public void addObserverToAll(TrafficObserver observer) {
        for (Intersection i : intersections.values()) {
            i.addObserver(observer);
        }
    }

    // Start cycling on all intersections -- each gets its own daemon thread
    public void startAll() {
        for (Intersection i : intersections.values()) {
            i.start();
        }
        System.out.println("[System] All intersections started.");
    }

    // Graceful shutdown -- stop all cycle threads
    public void stopAll() {
        for (Intersection i : intersections.values()) {
            i.stop();
        }
        System.out.println("[System] All intersections stopped.");
    }

    public Intersection getIntersection(String id) {
        return intersections.get(id);
    }
}