package com.andersondom.logistics.domain;

import java.time.Instant;
import java.util.UUID;

public record OperationalIncident(
        UUID id,
        UUID deliveryId,
        IncidentSeverity severity,
        String summary,
        boolean resolved,
        Instant createdAt,
        Instant resolvedAt
) {
    public OperationalIncident resolve(Instant now) {
        return new OperationalIncident(id, deliveryId, severity, summary, true, createdAt, now);
    }
}
