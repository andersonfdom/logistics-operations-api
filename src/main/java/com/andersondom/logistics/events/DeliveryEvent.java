package com.andersondom.logistics.events;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Immutable integration event. eventId is the idempotency key; aggregateId is the Kafka partition key. */
public record DeliveryEvent(UUID eventId, String aggregateId, String type, Instant occurredAt, String payload) {
    public DeliveryEvent {
        Objects.requireNonNull(eventId); Objects.requireNonNull(aggregateId);
        Objects.requireNonNull(type); Objects.requireNonNull(occurredAt); Objects.requireNonNull(payload);
        if (aggregateId.isBlank() || type.isBlank()) throw new IllegalArgumentException("aggregateId and type are required");
    }
    public String partitionKey() { return aggregateId; }
}
