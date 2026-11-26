package com.apex.inventory.outbox;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;

@ConfigurationProperties("apex.outbox")
public record OutboxSettings(boolean enabled, String functionName, String region, URI endpoint,
                             int batchSize, int pollDelayMs, int leaseSeconds) {}
