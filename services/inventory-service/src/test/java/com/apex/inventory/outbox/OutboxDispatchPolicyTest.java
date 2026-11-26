package com.apex.inventory.outbox;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OutboxDispatchPolicyTest {
    @Test void retryDelayIsExponentialAndCapped() {
        assertThat(OutboxDispatchPolicy.retryDelay(1).toSeconds()).isEqualTo(5);
        assertThat(OutboxDispatchPolicy.retryDelay(2).toSeconds()).isEqualTo(10);
        assertThat(OutboxDispatchPolicy.retryDelay(5).toSeconds()).isEqualTo(80);
        assertThat(OutboxDispatchPolicy.retryDelay(20).toSeconds()).isEqualTo(300);
    }

    @Test void rejectsNonPositiveAttempt() {
        assertThatThrownBy(() -> OutboxDispatchPolicy.retryDelay(0)).isInstanceOf(IllegalArgumentException.class);
    }
}
