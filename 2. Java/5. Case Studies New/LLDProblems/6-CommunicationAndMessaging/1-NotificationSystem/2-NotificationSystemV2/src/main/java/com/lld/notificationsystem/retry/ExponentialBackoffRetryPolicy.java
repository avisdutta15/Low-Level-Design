package com.lld.notificationsystem.retry;

import java.util.function.BooleanSupplier;

// Exponential backoff -- retry with increasing delays (50ms, 100ms, 200ms, ...)
public class ExponentialBackoffRetryPolicy implements RetryPolicy {
    private final int maxRetries;
    private final int baseDelayMs;

    public ExponentialBackoffRetryPolicy(int maxRetries, int baseDelayMs) {
        this.maxRetries = maxRetries;
        this.baseDelayMs = baseDelayMs;
    }

    @Override
    public boolean execute(BooleanSupplier action, String context) {
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            if (action.getAsBoolean()) return true;

            if (attempt < maxRetries) {
                int delay = baseDelayMs * (int) Math.pow(2, attempt - 1);
                System.out.println("    [" + context + "] Failed. Backing off " + delay + "ms... ("
                        + attempt + "/" + maxRetries + ")");
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        System.out.println("    [" + context + "] FAILED after " + maxRetries + " retries with backoff.");
        return false;
    }
}
