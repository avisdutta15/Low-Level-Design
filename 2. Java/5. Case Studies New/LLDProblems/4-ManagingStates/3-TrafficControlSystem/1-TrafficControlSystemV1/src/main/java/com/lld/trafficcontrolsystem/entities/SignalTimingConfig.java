package com.lld.trafficcontrolsystem.entities;

/**
 * Configurable timing for signal phases at an intersection.
 * Takes seconds as input, stores milliseconds internally.
 * Red duration is COMPUTED (= opposing green + yellow) -- cannot be inconsistent.
 */
public class SignalTimingConfig {
    private final long greenDurationMs;   // how long the active pair stays GREEN
    private final long yellowDurationMs;  // how long the transition YELLOW lasts

    public SignalTimingConfig(int greenSeconds, int yellowSeconds) {
        this.greenDurationMs = greenSeconds * 1000L;
        this.yellowDurationMs = yellowSeconds * 1000L;
    }

    public long getGreenDurationMs() { return greenDurationMs; }
    public long getYellowDurationMs() { return yellowDurationMs; }

    // Red = opposing pair's green + yellow. DERIVED, not stored.
    // When N/S is green for 5s and yellow for 2s, E/W is red for exactly 7s.
    public long getRedDurationMs() { return greenDurationMs + yellowDurationMs; }
}