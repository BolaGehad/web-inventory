package com.apex.inventory.catalogue;

import java.time.Instant;
import java.util.UUID;

public record Category(UUID id, String name, String description, long productCount, Instant createdAt, Instant updatedAt) {}
