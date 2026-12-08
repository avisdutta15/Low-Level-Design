package com.lld.trafficcontrolsystem;

import com.lld.trafficcontrolsystem.entities.*;
import com.lld.trafficcontrolsystem.enums.Direction;
import com.lld.trafficcontrolsystem.observer.CentralMonitor;

/**
 * V2: Normal cycle + emergency override.
 *
 * Scenario:
 *   1. Normal operation for 3 seconds (N/S and E/W alternate)
 *   2. AMBULANCE approaching from EAST -- emergency override
 *   3. Hold emergency green for 5 seconds
 *   4. Clear emergency -- resume normal cycle
 *   5. Normal operation for 10 more seconds
 */
public class Main {
    public static void main(String[] args) throws InterruptedException {
        TrafficControlSystem system = new TrafficControlSystem();

        // Single intersection -- 5s green, 2s yellow
        Intersection mainSt = system.registerIntersection("Main-St",
                new SignalTimingConfig(5, 2));

        CentralMonitor monitor = new CentralMonitor();
        system.addObserverToAll(monitor);

        system.startAll();

        // Let normal cycle run for 3 seconds -- N/S will be GREEN
        System.out.println("\n--- Normal operation for 3 seconds ---\n");
        Thread.sleep(3000);

        // Emergency: ambulance approaching from East while N/S is green
        // emergencyOverride will: N/S GREEN -> YELLOW -> RED, then EAST -> GREEN
        System.out.println("\n--- AMBULANCE approaching from East! ---\n");
        mainSt.emergencyOverride(Direction.EAST);

        // Hold emergency green for 5 seconds (ambulance passes)
        Thread.sleep(5000);

        // Clear emergency -- cycle thread restarts from N/S GREEN
        mainSt.clearEmergency();

        System.out.println("\n--- Resumed normal operation for 10 seconds ---\n");
        Thread.sleep(10_000);

        System.out.println("\n--- Stopping ---");
        system.stopAll();

        System.out.println("\nFinal states: " + mainSt.getCurrentStates());
    }
}