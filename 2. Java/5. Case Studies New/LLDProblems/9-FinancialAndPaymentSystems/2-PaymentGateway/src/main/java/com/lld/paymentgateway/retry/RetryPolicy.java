package com.lld.paymentgateway.retry;

import java.util.function.Supplier;

// Exponential backoff retry for provider calls.
// delay doubles each attempt: 100ms, 200ms, 400ms...
public class RetryPolicy {
    private final int maxRetries;
    private final long initialDelayMs;
    private final double backoffMultiplier;

    public RetryPolicy(int maxRetries, long initialDelayMs, double backoffMultiplier) {
        this.maxRetries = maxRetries;
        this.initialDelayMs = initialDelayMs;
        this.backoffMultiplier = backoffMultiplier;
    }

    // Execute action with retries. Returns result on success. Throws last exception on failure.
    public <T> T execute(Supplier<T> action) {
        long delay = initialDelayMs;
        Exception lastException = null;

        for (int attempt = 1; attempt <= maxRetries + 1; attempt++) {
            try {
                return action.get();
            } catch (Exception e) {
                lastException = e;
                System.out.println("  [Retry] Attempt " + attempt + " failed: " + e.getMessage());
                if (attempt <= maxRetries) {
                    try { Thread.sleep(delay); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); break; }
                    delay = (long) (delay * backoffMultiplier);
                }
            }
        }
        throw new RuntimeException("All " + (maxRetries + 1) + " attempts failed", lastException);
    }
}