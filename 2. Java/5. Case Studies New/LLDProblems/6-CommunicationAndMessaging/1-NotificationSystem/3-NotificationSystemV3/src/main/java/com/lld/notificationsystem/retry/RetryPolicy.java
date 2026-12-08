package com.lld.notificationsystem.retry;

import java.util.function.BooleanSupplier;

public interface RetryPolicy {
    boolean execute(BooleanSupplier action, String context);
}
