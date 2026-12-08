package com.lld.trafficcontrolsystem.entities;

import com.lld.trafficcontrolsystem.enums.Direction;
import com.lld.trafficcontrolsystem.enums.SignalState;
import com.lld.trafficcontrolsystem.observer.TrafficObserver;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Manages 4 traffic lights (N, S, E, W) with safe phase cycling.
 * At any time, one pair (N/S or E/W) is green while the other is red.
 *
 * Safety invariant: only one axis can be non-RED at any moment.
 * Enforced by the structure of the cycle loop -- all transitions happen
 * sequentially on a single thread, so no conflicting greens are possible.
 *
 * No lock needed in V1: only one thread (the cycle thread) ever modifies lights.
 * V2 introduces emergencyOverride() called from an external thread, which is
 * when a per-intersection lock becomes necessary.
 */
public class Intersection {
    private final String id;
    private final Map<Direction, TrafficLight> lights;
    private final SignalTimingConfig config;
    private final List<TrafficObserver> observers = new CopyOnWriteArrayList<>();

    // Cycle state
    private boolean northSouthActive = true;
    private volatile boolean running = false;
    private Thread cycleThread;

    public Intersection(String id, SignalTimingConfig config) {
        this.id = id;
        this.config = config;
        this.lights = new LinkedHashMap<>();
        for (Direction d : Direction.values()) {
            lights.put(d, new TrafficLight(d));
        }
    }

    public String getId() { return id; }

    public void addObserver(TrafficObserver observer) { observers.add(observer); }
    public void removeObserver(TrafficObserver observer) { observers.remove(observer); }

    // -- Start / Stop -------------------------------------------------------

    public void start() {
        if (running) return;
        running = true;
        cycleThread = new Thread(this::runCycle);
        cycleThread.setDaemon(true);
        cycleThread.setName("Intersection-" + id);
        cycleThread.start();
    }

    public void stop() {
        running = false;
        if (cycleThread != null) {
            cycleThread.interrupt();
            try {
                cycleThread.join(10_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    // -- Cycle Loop ---------------------------------------------------------
    // Single thread -- no lock needed.
    // All light mutations happen here, sequentially, on this one thread.

    private void runCycle() {
        // Initialize: N/S green, E/W red
        setPairState(Direction.NORTH, Direction.SOUTH, SignalState.GREEN);
        setPairState(Direction.EAST, Direction.WEST, SignalState.RED);
        northSouthActive = true;

        while (running) {
            Direction activeA, activeB, waitingA, waitingB;
            if (northSouthActive) {
                activeA = Direction.NORTH;  activeB = Direction.SOUTH;
                waitingA = Direction.EAST;  waitingB = Direction.WEST;
            } else {
                activeA = Direction.EAST;   activeB = Direction.WEST;
                waitingA = Direction.NORTH;  waitingB = Direction.SOUTH;
            }

            // Phase 1: Active pair is GREEN -- hold for green duration
            sleep(config.getGreenDurationMs());
            if (!running) break;

            // Phase 2: Active pair transitions to YELLOW
            setPairState(activeA, activeB, SignalState.YELLOW);
            sleep(config.getYellowDurationMs());
            if (!running) break;

            // Phase 3: Active pair goes RED, waiting pair goes GREEN
            setPairState(activeA, activeB, SignalState.RED);
            setPairState(waitingA, waitingB, SignalState.GREEN);

            northSouthActive = !northSouthActive;
        }
    }

    // -- Helper Methods -----------------------------------------------------

    private void setPairState(Direction a, Direction b, SignalState state) {
        setLightState(a, state);
        setLightState(b, state);
    }

    private void setLightState(Direction direction, SignalState newState) {
        TrafficLight light = lights.get(direction);
        SignalState oldState = light.getCurrentState();
        if (oldState == newState) return; // no change, no notification
        light.setState(newState);
        notifyObservers(direction.name(), oldState.name(), newState.name());
    }

    private void notifyObservers(String direction, String oldState, String newState) {
        for (TrafficObserver observer : observers) {
            try {
                observer.onSignalChanged(id, direction, oldState, newState);
            } catch (Exception ignored) {
            }
        }
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            // shutdown signal -- running flag will be false
        }
    }

    // -- Status -------------------------------------------------------------

    public Map<Direction, SignalState> getCurrentStates() {
        Map<Direction, SignalState> states = new LinkedHashMap<>();
        for (var entry : lights.entrySet()) {
            states.put(entry.getKey(), entry.getValue().getCurrentState());
        }
        return states;
    }
}
