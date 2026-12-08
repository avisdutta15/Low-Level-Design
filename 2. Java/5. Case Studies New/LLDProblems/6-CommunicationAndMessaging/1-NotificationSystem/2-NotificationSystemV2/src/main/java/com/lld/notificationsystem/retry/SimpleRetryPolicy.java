package com.lld.notificationsystem.retry;

import java.util.function.BooleanSupplier;

// Simple retry -- try up to maxRetries times, no delay.
public class SimpleRetryPolicy implements RetryPolicy {
    private final int maxRetries;

    public SimpleRetryPolicy(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    @Override
    public boolean execute(BooleanSupplier action, String context) {
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            if (action.getAsBoolean()) return true;

            if (attempt < maxRetries) {
                System.out.println("    [" + context + "] Retrying... (" + attempt + "/" + maxRetries + ")");
            }
        }
        System.out.println("    [" + context + "] FAILED after " + maxRetries + " retries.");
        return false;
    }
}
