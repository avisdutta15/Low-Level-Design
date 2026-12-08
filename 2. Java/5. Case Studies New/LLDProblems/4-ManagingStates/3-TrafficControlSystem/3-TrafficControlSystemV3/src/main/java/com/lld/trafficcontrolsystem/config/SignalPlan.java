package com.lld.trafficcontrolsystem.config;

import java.util.List;

/**
 * Ordered list of SignalPhases to cycle through.
 * Configurable per intersection -- different intersections can have different plans.
 *
 * Example: standard 4-way plan:
 *   [NS_GREEN(5s), NS_YELLOW(2s), EW_GREEN(5s), EW_YELLOW(2s)]
 *
 * Example: T-intersection plan (no WEST):
 *   [NS_GREEN(5s), NS_YELLOW(2s), E_ONLY_GREEN(5s), E_ONLY_YELLOW(2s)]
 */
public class SignalPlan {
    private final List<SignalPhase> phases;

    public SignalPlan(List<SignalPhase> phases) {
        if (phases == null || phases.isEmpty()) {
            throw new IllegalArgumentException("SignalPlan must have at least one phase");
        }
        this.phases = List.copyOf(phases); // immutable -- plan cannot be modified after creation
    }

    public SignalPhase getPhase(int index) { return phases.get(index); }
    public int size() { return phases.size(); }

    // -- Factory for standard 4-way plan --

    public static SignalPlan standard4Way(long greenMs, long yellowMs) {
        return new SignalPlan(List.of(
                SignalPhase.nsGreen(greenMs),
                SignalPhase.nsYellow(yellowMs),
                SignalPhase.ewGreen(greenMs),
                SignalPhase.ewYellow(yellowMs)
        ));
    }
}