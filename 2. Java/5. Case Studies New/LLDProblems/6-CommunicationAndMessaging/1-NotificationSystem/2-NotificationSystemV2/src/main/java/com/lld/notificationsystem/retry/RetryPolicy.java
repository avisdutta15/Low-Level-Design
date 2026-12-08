package com.lld.notificationsystem.retry;

import java.util.function.BooleanSupplier;

public interface RetryPolicy {
    // Executes the action with retry logic. Returns true if action eventually succeeded.
    boolean execute(BooleanSupplier action, String context);
}
