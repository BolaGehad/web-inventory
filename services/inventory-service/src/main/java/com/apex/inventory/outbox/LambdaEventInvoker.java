package com.apex.inventory.outbox;

public interface LambdaEventInvoker {
    void invoke(String payload);
}
