package com.lld.notificationsystem.retry;

import java.util.function.BooleanSupplier;

// No retry -- try once, done.
public class NoRetryPolicy implements RetryPolicy {
    @Override
    public boolean execute(BooleanSupplier action, String context) {
        boolean success = action.getAsBoolean();
        if (!success) {
            System.out.println("    [" + context + "] Failed. No retry configured.");
        }
        return success;
    }
}
