package com.lld.trafficcontrolsystem;

import com.lld.trafficcontrolsystem.config.SignalPhase;
import com.lld.trafficcontrolsystem.config.SignalPlan;
import com.lld.trafficcontrolsystem.entities.*;
import com.lld.trafficcontrolsystem.enums.Direction;
import com.lld.trafficcontrolsystem.enums.SignalState;
import com.lld.trafficcontrolsystem.observer.CentralMonitor;

import java.util.List;
import java.util.Map;

/**
 * V3: Phase-plan driven intersection.
 *
 * Demonstrates:
 *   1. Standard 4-way intersection using the factory plan
 *   2. Custom T-intersection plan (no WEST traffic)
 *   3. Emergency override on a plan-based intersection
 */
public class Main {
    public static void main(String[] args) throws InterruptedException {
        TrafficControlSystem system = new TrafficControlSystem();

        // --- Standard 4-way intersection using factory plan ---
        SignalPlan standard = SignalPlan.standard4Way(5000, 2000);
        Intersection mainSt = system.registerIntersection("Main-St", standard, 2000);

        // --- Custom T-intersection (North, South, East only -- no WEST traffic) ---
        SignalPlan tPlan = new SignalPlan(List.of(
                new SignalPhase("NS_GREEN", Map.of(
                        Direction.NORTH, SignalState.GREEN, Direction.SOUTH, SignalState.GREEN,
                        Direction.EAST, SignalState.RED, Direction.WEST, SignalState.RED), 4000),
                new SignalPhase("NS_YELLOW", Map.of(
                        Direction.NORTH, SignalState.YELLOW, Direction.SOUTH, SignalState.YELLOW,
                        Direction.EAST, SignalState.RED, Direction.WEST, SignalState.RED), 1500),
                new SignalPhase("E_ONLY_GREEN", Map.of(
                        Direction.NORTH, SignalState.RED, Direction.SOUTH, SignalState.RED,
                        Direction.EAST, SignalState.GREEN, Direction.WEST, SignalState.RED), 3000),
                new SignalPhase("E_ONLY_YELLOW", Map.of(
                        Direction.NORTH, SignalState.RED, Direction.SOUTH, SignalState.RED,
                        Direction.EAST, SignalState.YELLOW, Direction.WEST, SignalState.RED), 1500)
        ));
        Intersection tIntersection = system.registerIntersection("T-Junction", tPlan, 1500);

        CentralMonitor monitor = new CentralMonitor();
        system.addObserverToAll(monitor);
        system.startAll();

        System.out.println("\n--- Normal operation for 12 seconds ---\n");
        Thread.sleep(12_000);

        // Emergency on the standard intersection
        System.out.println("\n--- AMBULANCE from EAST at Main-St ---\n");
        mainSt.emergencyOverride(Direction.EAST);
        Thread.sleep(5000);
        mainSt.clearEmergency();

        System.out.println("\n--- Running 10 more seconds ---\n");
        Thread.sleep(10_000);

        system.stopAll();
        System.out.println("\nFinal: Main-St  " + mainSt.getCurrentStates());
        System.out.println("Final: T-Junct  " + tIntersection.getCurrentStates());
    }
}