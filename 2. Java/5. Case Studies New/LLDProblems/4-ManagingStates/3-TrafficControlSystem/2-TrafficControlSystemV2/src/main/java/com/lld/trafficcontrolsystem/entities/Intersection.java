package com.lld.trafficcontrolsystem.entities;

import com.lld.trafficcontrolsystem.enums.Direction;
import com.lld.trafficcontrolsystem.enums.SignalState;
import com.lld.trafficcontrolsystem.observer.TrafficObserver;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * V2: Adds emergency vehicle override on top of V1.
 *
 * New compared to V1:
 *   - emergencyOverride(Direction): safely transition all greens -> yellow -> red,
 *     then give GREEN to the emergency direction only.
 *   - clearEmergency(): resume normal cycle from scratch.
 *   - volatile boolean inEmergency: cycle loop checks this and exits when set.
 *
 * Safety during emergency:
 *   We NEVER skip yellow. Even in an emergency, currently-green lights go
 *   YELLOW -> RED before the emergency direction gets GREEN.
 */
public class Intersection {
    private final String id;
    private final Map<Direction, TrafficLight> lights;
    private final SignalTimingConfig config;
    private final List<TrafficObserver> observers = new CopyOnWriteArrayList<>();

    // Cycle state
    private boolean northSouthActive = true;  // true = N/S is active pair
    private volatile boolean running = false;  // shutdown flag -- visible across threads
    private volatile boolean inEmergency = false;  // set by emergencyOverride, checked by cycle loop
    private Thread cycleThread;
    private final Object lock = new Object();  // per-intersection lock -- needed because emergency runs on a different thread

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

    // -- Start / Stop 

    public void start() {
        if (running) return;
        running = true;
        inEmergency = false;
        startCycleThread();
    }

    public void stop() {
        running = false;
        inEmergency = false;
        if (cycleThread != null) {
            cycleThread.interrupt();
            try {
                cycleThread.join(10_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void startCycleThread() {
        cycleThread = new Thread(this::runCycle);
        cycleThread.setDaemon(true);
        cycleThread.setName("Intersection-" + id);
        cycleThread.start();
    }

    // -- Emergency Override (V2) 

    public void emergencyOverride(Direction direction) {
        synchronized (lock) {
            TrafficLight target = lights.get(direction);
            if (target.getCurrentState() == SignalState.GREEN) {
                System.out.println("[Emergency] " + id + " | " + direction + " already GREEN -- no action needed.");
                return;
            }

            System.out.println("[Emergency] " + id + " | Override requested for " + direction);
            inEmergency = true;

            for (TrafficLight light : lights.values()) {
                if (light.getCurrentState() == SignalState.GREEN) {
                    setLightState(light.getDirection(), SignalState.YELLOW);
                }
            }
        }

        sleep(config.getYellowDurationMs());

        synchronized (lock) {
            for (TrafficLight light : lights.values()) {
                if (light.getCurrentState() != SignalState.RED) {
                    setLightState(light.getDirection(), SignalState.RED);
                }
            }
            setLightState(direction, SignalState.GREEN);
        }

        System.out.println("[Emergency] " + id + " | " + direction + " is now GREEN for emergency vehicle.");
    }

    public void clearEmergency() {
        if (!inEmergency) return;
        System.out.println("[Emergency] " + id + " | Emergency cleared -- resuming normal cycle.");
        synchronized (lock) {
            inEmergency = false;
            if (cycleThread != null) {
                cycleThread.interrupt();
                try { cycleThread.join(5000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
            startCycleThread();
        }
    }

    // -- Cycle Loop 

    private void runCycle() {
        synchronized (lock) {
            setPairState(Direction.NORTH, Direction.SOUTH, SignalState.GREEN);
            setPairState(Direction.EAST, Direction.WEST, SignalState.RED);
            northSouthActive = true;
        }

        while (running && !inEmergency) {
            Direction activeA, activeB, waitingA, waitingB;
            if (northSouthActive) {
                activeA = Direction.NORTH;  activeB = Direction.SOUTH;
                waitingA = Direction.EAST;  waitingB = Direction.WEST;
            } else {
                activeA = Direction.EAST;   activeB = Direction.WEST;
                waitingA = Direction.NORTH;  waitingB = Direction.SOUTH;
            }

            sleep(config.getGreenDurationMs());
            if (!running || inEmergency) break;

            synchronized (lock) {
                setPairState(activeA, activeB, SignalState.YELLOW);
            }
            sleep(config.getYellowDurationMs());
            if (!running || inEmergency) break;

            synchronized (lock) {
                setPairState(activeA, activeB, SignalState.RED);
                setPairState(waitingA, waitingB, SignalState.GREEN);
            }

            northSouthActive = !northSouthActive;
        }
    }

    // -- Helper Methods 

    private void setPairState(Direction a, Direction b, SignalState state) {
        setLightState(a, state);
        setLightState(b, state);
    }

    private void setLightState(Direction direction, SignalState newState) {
        TrafficLight light = lights.get(direction);
        SignalState oldState = light.getCurrentState();
        if (oldState == newState) return;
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
            // shutdown or emergency signal
        }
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
