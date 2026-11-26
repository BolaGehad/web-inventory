package com.apex.inventory.outbox;

import java.time.Duration;

public final class OutboxDispatchPolicy {
    public static final int MAX_ATTEMPTS = 5;
    private OutboxDispatchPolicy() {}

    public static Duration retryDelay(int failedAttempt) {
        if (failedAttempt < 1) throw new IllegalArgumentException("Attempt must be positive");
        return Duration.ofSeconds(Math.min(300, 5L << Math.min(failedAttempt - 1, 6)));
    }
}
