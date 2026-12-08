package com.lld.trafficcontrolsystem.entities;

import com.lld.trafficcontrolsystem.config.SignalPlan;
import com.lld.trafficcontrolsystem.observer.TrafficObserver;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Central registry for all intersections.
 * V3: takes a SignalPlan per intersection instead of SignalTimingConfig.
 */
public class TrafficControlSystem {
    // ConcurrentHashMap: thread-safe registry for add/remove from any thread
    private final ConcurrentHashMap<String, Intersection> intersections = new ConcurrentHashMap<>();

    public Intersection registerIntersection(String id, SignalPlan plan, long yellowDurationMs) {
        Intersection intersection = new Intersection(id, plan, yellowDurationMs);
        intersections.put(id, intersection);
        System.out.println("[System] Registered '" + id + "'");
        return intersection;
    }

    public void addObserverToAll(TrafficObserver observer) {
        for (Intersection i : intersections.values()) i.addObserver(observer);
    }

    // Start cycling on all intersections
    public void startAll() {
        for (Intersection i : intersections.values()) i.start();
        System.out.println("[System] All intersections started.");
    }

    // Graceful shutdown
    public void stopAll() {
        for (Intersection i : intersections.values()) i.stop();
        System.out.println("[System] All intersections stopped.");
    }

    public Intersection getIntersection(String id) { return intersections.get(id); }
}