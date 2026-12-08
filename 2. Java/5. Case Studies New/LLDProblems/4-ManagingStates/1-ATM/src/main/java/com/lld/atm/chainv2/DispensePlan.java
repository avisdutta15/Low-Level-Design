package com.lld.atm.chainv2;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Immutable result of the planning phase.
 * Contains the denomination -> count mapping if successful.
 * No ATM state is mutated to produce this - safe to discard on failure.
 */
public class DispensePlan {
    private final boolean success;
    private final Map<Integer, Integer> notes; // denomination -> count to dispense

    private DispensePlan(boolean success, Map<Integer, Integer> notes) {
        this.success = success;
        this.notes = notes;
    }

    public static DispensePlan failed() {
        return new DispensePlan(false, Map.of());
    }

    public static DispensePlan of(Map<Integer, Integer> notes) {
        return new DispensePlan(true, notes);
    }

    public boolean isSuccess() { return success; }
    public Map<Integer, Integer> getNotes() { return notes; }

    /**
     * Merges this plan with another (from the next handler in the chain).
     * Returns a new combined plan.
     */
    public DispensePlan merge(DispensePlan other) {
        if (!other.success) return failed();
        Map<Integer, Integer> merged = new LinkedHashMap<>(this.notes);
        merged.putAll(other.notes);
        return DispensePlan.of(merged);
    }

    @Override
    public String toString() {
        return "DispensePlan{success=" + success + ", notes=" + notes + "}";
    }
}
