package com.lld.trafficcontrolsystem.config;

import com.lld.trafficcontrolsystem.enums.Direction;
import com.lld.trafficcontrolsystem.enums.SignalState;

import java.util.EnumMap;
import java.util.Map;

/**
 * One step in the signal cycle.
 * Maps each Direction to a SignalState + holds the duration.
 *
 * Example: NS_GREEN phase:
 *   NORTH=GREEN, SOUTH=GREEN, EAST=RED, WEST=RED, duration=5000ms
 *
 * Safety: validated at construction -- at most one axis (NS or EW) can be non-RED.
 */
public class SignalPhase {
    private final String name;
    private final EnumMap<Direction, SignalState> directionStates;  // what state each direction should be in
    private final long durationMs;  // how long this phase lasts

    public SignalPhase(String name, Map<Direction, SignalState> directionStates, long durationMs) {
        this.name = name;
        this.directionStates = new EnumMap<>(directionStates);
        this.durationMs = durationMs;
        validate();
    }

    private void validate() {
        // Safety: at most one axis can be non-RED
        boolean nsActive = isActive(Direction.NORTH) || isActive(Direction.SOUTH);
        boolean ewActive = isActive(Direction.EAST) || isActive(Direction.WEST);
        if (nsActive && ewActive) {
            throw new IllegalArgumentException("SignalPhase '" + name
                    + "' has conflicting axes: both NS and EW are non-RED");
        }
    }

    private boolean isActive(Direction d) {
        SignalState s = directionStates.get(d);
        return s != null && s != SignalState.RED;
    }

    public String getName() { return name; }
    public long getDurationMs() { return durationMs; }

    public SignalState getState(Direction direction) {
        return directionStates.getOrDefault(direction, SignalState.RED);
    }

    public Map<Direction, SignalState> getDirectionStates() {
        return new EnumMap<>(directionStates);
    }

    // -- Factory methods for standard 4-way phases --

    public static SignalPhase nsGreen(long durationMs) {
        return new SignalPhase("NS_GREEN", Map.of(
                Direction.NORTH, SignalState.GREEN, Direction.SOUTH, SignalState.GREEN,
                Direction.EAST, SignalState.RED, Direction.WEST, SignalState.RED), durationMs);
    }

    public static SignalPhase nsYellow(long durationMs) {
        return new SignalPhase("NS_YELLOW", Map.of(
                Direction.NORTH, SignalState.YELLOW, Direction.SOUTH, SignalState.YELLOW,
                Direction.EAST, SignalState.RED, Direction.WEST, SignalState.RED), durationMs);
    }

    public static SignalPhase ewGreen(long durationMs) {
        return new SignalPhase("EW_GREEN", Map.of(
                Direction.NORTH, SignalState.RED, Direction.SOUTH, SignalState.RED,
                Direction.EAST, SignalState.GREEN, Direction.WEST, SignalState.GREEN), durationMs);
    }

    public static SignalPhase ewYellow(long durationMs) {
        return new SignalPhase("EW_YELLOW", Map.of(
                Direction.NORTH, SignalState.RED, Direction.SOUTH, SignalState.RED,
                Direction.EAST, SignalState.YELLOW, Direction.WEST, SignalState.YELLOW), durationMs);
    }

    @Override
    public String toString() { return name + " (" + durationMs + "ms)"; }
}