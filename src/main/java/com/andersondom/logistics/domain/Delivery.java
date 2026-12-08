package com.andersondom.logistics.domain;

import java.time.Instant;
import java.util.UUID;

public record Delivery(
        UUID id,
        String trackingCode,
        String originHub,
        String destinationCity,
        DeliveryStatus status,
        Instant promisedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public Delivery withStatus(DeliveryStatus nextStatus, Instant now) {
        return new Delivery(id, trackingCode, originHub, destinationCity, nextStatus, promisedAt, createdAt, now);
    }
}
