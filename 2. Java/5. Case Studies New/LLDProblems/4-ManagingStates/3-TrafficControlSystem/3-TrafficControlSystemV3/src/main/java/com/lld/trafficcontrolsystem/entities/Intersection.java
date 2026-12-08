package com.lld.trafficcontrolsystem.entities;

import com.lld.trafficcontrolsystem.config.SignalPhase;
import com.lld.trafficcontrolsystem.config.SignalPlan;
import com.lld.trafficcontrolsystem.enums.Direction;
import com.lld.trafficcontrolsystem.enums.SignalState;
import com.lld.trafficcontrolsystem.observer.TrafficObserver;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * V3: Phase-plan driven intersection with emergency override.
 *
 * Evolution from V1/V2:
 *   V1: Hardcoded pair-based boolean toggle (N/S vs E/W)
 *   V2: + Emergency override with safe yellow transition
 *   V3: Pair toggle replaced by SignalPhase + SignalPlan config objects.
 *       The cycle loop iterates over the plan's phases instead of toggling a boolean.
 *       Supports any intersection shape (4-way, T-intersection, 5-way).
 *       Emergency override still works -- same logic, applied on top of the plan.
 *
 * Safety invariant:
 *   SignalPhase validates at construction that at most one axis is non-RED.
 *   applyPhase() sets ALL lights atomically inside a synchronized block.
 *   No window for conflicting greens.
 */
public class Intersection {
    private final String id;
    private final Map<Direction, TrafficLight> lights;
    private final SignalPlan plan;
    private final long yellowDurationMs;  // used during emergency yellow transition // used during emergency transitions
    private final List<TrafficObserver> observers = new CopyOnWriteArrayList<>();

    // Cycle state
    private int currentPhaseIndex = 0;
    private volatile boolean running = false;
    private volatile boolean inEmergency = false;
    private Thread cycleThread;
    private final Object lock = new Object();  // per-intersection lock for atomic phase application + emergency

    public Intersection(String id, SignalPlan plan, long yellowDurationMs) {
        this.id = id;
        this.plan = plan;
        this.yellowDurationMs = yellowDurationMs;
        this.lights = new LinkedHashMap<>();
        for (Direction d : Direction.values()) {
            lights.put(d, new TrafficLight(d));
        }
    }

    public String getId() { return id; }

    public void addObserver(TrafficObserver observer) { observers.add(observer); }
    public void removeObserver(TrafficObserver observer) { observers.remove(observer); }

    // -- Start / Stop --------------------------------------------------

    public void start() {
        if (running) return;
        running = true;
        inEmergency = false;
        currentPhaseIndex = 0;
        startCycleThread();
    }

    public void stop() {
        running = false;
        inEmergency = false;
        if (cycleThread != null) {
            cycleThread.interrupt();
            try { cycleThread.join(10_000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }

    private void startCycleThread() {
        cycleThread = new Thread(this::runCycle);
        cycleThread.setDaemon(true);
        cycleThread.setName("Intersection-" + id);
        cycleThread.start();
    }

    // -- Emergency Override (from V2) ----------------------------------

    public void emergencyOverride(Direction direction) {
        synchronized (lock) {
            TrafficLight target = lights.get(direction);
            if (target.getCurrentState() == SignalState.GREEN) {
                System.out.println("[Emergency] " + id + " | " + direction + " already GREEN -- no action.");
                return;
            }
            System.out.println("[Emergency] " + id + " | Override for " + direction);
            inEmergency = true;

            for (TrafficLight light : lights.values()) {
                if (light.getCurrentState() == SignalState.GREEN) {
                    setLightState(light.getDirection(), SignalState.YELLOW);
                }
            }
        }

        sleep(yellowDurationMs);

        synchronized (lock) {
            for (TrafficLight light : lights.values()) {
                if (light.getCurrentState() != SignalState.RED) {
                    setLightState(light.getDirection(), SignalState.RED);
                }
            }
            setLightState(direction, SignalState.GREEN);
        }
        System.out.println("[Emergency] " + id + " | " + direction + " GREEN for emergency.");
    }

    public void clearEmergency() {
        if (!inEmergency) return;
        System.out.println("[Emergency] " + id + " | Cleared -- resuming.");
        synchronized (lock) {
            inEmergency = false;
            if (cycleThread != null) {
                cycleThread.interrupt();
                try { cycleThread.join(5000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
            currentPhaseIndex = 0; // restart from first phase
            startCycleThread();
        }
    }

    // -- Cycle Loop (V3: plan-driven) ----------------------------------

    private void runCycle() {
        // Apply first phase immediately
        synchronized (lock) {
            applyPhase(plan.getPhase(currentPhaseIndex));
        }

        while (running && !inEmergency) {
            // Hold current phase for its duration
            sleep(plan.getPhase(currentPhaseIndex).getDurationMs());
            if (!running || inEmergency) break;

            // Advance to next phase (circular)
            currentPhaseIndex = (currentPhaseIndex + 1) % plan.size();

            // Apply phase atomically
            synchronized (lock) {
                applyPhase(plan.getPhase(currentPhaseIndex));
            }
        }
    }

    private void applyPhase(SignalPhase phase) {
        for (Direction d : Direction.values()) {
            setLightState(d, phase.getState(d));
        }
    }

    // -- Helpers --------------------------------------------------

    private void setLightState(Direction direction, SignalState newState) {
        TrafficLight light = lights.get(direction);
        SignalState oldState = light.getCurrentState();
        if (oldState == newState) return;
        light.setState(newState);
        notifyObservers(direction.name(), oldState.name(), newState.name());
    }

    private void notifyObservers(String direction, String oldState, String newState) {
        for (TrafficObserver observer : observers) {
            try { observer.onSignalChanged(id, direction, oldState, newState); }
            catch (Exception ignored) {}
        }
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { /* shutdown or emergency */ }
    }

    public Map<Direction, SignalState> getCurrentStates() {
        synchronized (lock) {
            Map<Direction, SignalState> states = new LinkedHashMap<>();
            for (var entry : lights.entrySet()) {
                states.put(entry.getKey(), entry.getValue().getCurrentState());
            }
            return states;
        }
    }
}