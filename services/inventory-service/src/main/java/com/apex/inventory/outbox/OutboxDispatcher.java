package com.apex.inventory.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConditionalOnProperty(prefix = "apex.outbox", name = "enabled", havingValue = "true")
public class OutboxDispatcher {
    private static final Logger log = LoggerFactory.getLogger(OutboxDispatcher.class);
    private final OutboxRepository repository;
    private final LambdaEventInvoker invoker;
    private final OutboxSettings settings;

    public OutboxDispatcher(OutboxRepository repository, LambdaEventInvoker invoker, OutboxSettings settings) {
        this.repository = repository;
        this.invoker = invoker;
        this.settings = settings;
    }

    @Scheduled(fixedDelayString = "${apex.outbox.poll-delay-ms:5000}")
    public void dispatch() {
        for (OutboxEvent event : repository.claim(settings.batchSize(), Duration.ofSeconds(settings.leaseSeconds()))) {
            try {
                invoker.invoke(event.payload());
                repository.markAccepted(event);
            } catch (Exception error) {
                repository.markFailed(event, error);
                log.warn("Outbox invocation failed for event {} (attempt {})", event.id(), event.attempts() + 1, error);
            }
        }
    }
}
