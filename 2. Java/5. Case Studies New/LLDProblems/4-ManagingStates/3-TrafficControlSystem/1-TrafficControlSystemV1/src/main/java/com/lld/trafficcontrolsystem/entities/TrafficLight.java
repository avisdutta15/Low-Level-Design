package com.lld.trafficcontrolsystem.entities;

import com.lld.trafficcontrolsystem.enums.Direction;
import com.lld.trafficcontrolsystem.enums.SignalState;

/**
 * A single traffic light for one direction at an intersection.
 * Simple display holder -- does NOT decide when to change.
 * The Intersection decides and calls setState().
 * This keeps the safety invariant centralized: only the Intersection
 * knows what all 4 lights should be, so it can prevent conflicts.
 */
public class TrafficLight {
    private final Direction direction;       // which direction this light faces
    private SignalState currentState;        // current signal color

    public TrafficLight(Direction direction) {
        this.direction = direction;
        this.currentState = SignalState.RED;  // safe default -- all start RED
    }

    public Direction getDirection() { return direction; }
    public SignalState getCurrentState() { return currentState; }

    // Called ONLY by Intersection -- never by external code
    public void setState(SignalState state) { this.currentState = state; }

    @Override
    public String toString() { return direction + ": " + currentState; }
}