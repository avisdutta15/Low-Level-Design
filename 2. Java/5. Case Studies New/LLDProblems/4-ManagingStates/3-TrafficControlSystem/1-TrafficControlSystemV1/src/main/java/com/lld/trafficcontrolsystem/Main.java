package com.lld.trafficcontrolsystem;

import com.lld.trafficcontrolsystem.entities.*;
import com.lld.trafficcontrolsystem.observer.CentralMonitor;

/**
 * V1: Basic traffic control -- pair-based cycle, configurable timing, observer monitoring.
 * Two intersections with different timings run independently.
 */
public class Main {
    public static void main(String[] args) throws InterruptedException {
        TrafficControlSystem system = new TrafficControlSystem();

        // Two intersections with different timings
        // Main-St: 5s green, 2s yellow. Broadway: 3s green, 1s yellow.
        Intersection mainSt = system.registerIntersection("Main-St",
                new SignalTimingConfig(5, 2));

        Intersection broadway = system.registerIntersection("Broadway",
                new SignalTimingConfig(3, 1));

        // Wire up central monitor -- will log every signal change from both intersections
        CentralMonitor monitor = new CentralMonitor();
        system.addObserverToAll(monitor);

        // Start all -- each intersection gets its own daemon cycle thread
        system.startAll();

        System.out.println("\n--- Running for 20 seconds ---\n");
        Thread.sleep(20_000);

        System.out.println("\n--- Stopping all intersections ---");
        system.stopAll();

        // Print final states -- lights freeze wherever they were when stop() was called
        System.out.println("\nFinal states:");
        System.out.println("  Main-St:  " + mainSt.getCurrentStates());
        System.out.println("  Broadway: " + broadway.getCurrentStates());
    }
}