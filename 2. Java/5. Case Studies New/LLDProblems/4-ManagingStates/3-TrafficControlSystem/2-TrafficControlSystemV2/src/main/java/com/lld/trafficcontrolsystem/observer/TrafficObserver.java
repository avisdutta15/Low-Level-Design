package com.lld.trafficcontrolsystem.observer;

/**
 * Observer interface for traffic signal changes.
 * Decouples monitoring from intersection logic.
 * Adding a new monitor (database, dashboard, alert) = new class + subscribe().
 * Zero changes to Intersection.
 */
public interface TrafficObserver {
    void onSignalChanged(String intersectionId, String direction,
                         String oldState, String newState);
}