package com.andersondom.logistics.service;

import com.andersondom.logistics.domain.Delivery;
import com.andersondom.logistics.domain.DeliveryStatus;
import com.andersondom.logistics.domain.IncidentSeverity;
import com.andersondom.logistics.domain.OperationalIncident;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LogisticsService {

    private final Map<UUID, Delivery> deliveries = new ConcurrentHashMap<>();
    private final Map<UUID, OperationalIncident> incidents = new ConcurrentHashMap<>();
    private final Clock clock;

    public LogisticsService() {
        this(Clock.systemUTC());
    }

    LogisticsService(Clock clock) {
        this.clock = clock;
    }

    public Delivery createDelivery(String trackingCode, String originHub, String destinationCity, Instant promisedAt) {
        boolean duplicate = deliveries.values().stream()
                .anyMatch(delivery -> delivery.trackingCode().equalsIgnoreCase(trackingCode));
        if (duplicate) {
            throw new ConflictException("Tracking code already exists: " + trackingCode);
        }

        Instant now = Instant.now(clock);
        Delivery delivery = new Delivery(
                UUID.randomUUID(), trackingCode, originHub, destinationCity,
                DeliveryStatus.CREATED, promisedAt, now, now);
        deliveries.put(delivery.id(), delivery);
        return delivery;
    }

    public List<Delivery> listDeliveries(Optional<DeliveryStatus> status) {
        return deliveries.values().stream()
                .filter(delivery -> status.map(value -> delivery.status() == value).orElse(true))
                .sorted(Comparator.comparing(Delivery::promisedAt))
                .toList();
    }

    public Delivery getDelivery(UUID id) {
        Delivery delivery = deliveries.get(id);
        if (delivery == null) {
            throw new NotFoundException("Delivery not found: " + id);
        }
        return delivery;
    }

    public Delivery updateStatus(UUID id, DeliveryStatus nextStatus) {
        Delivery current = getDelivery(id);
        if (!current.status().canTransitionTo(nextStatus)) {
            throw new ConflictException(
                    "Invalid status transition from " + current.status() + " to " + nextStatus);
        }
        Delivery updated = current.withStatus(nextStatus, Instant.now(clock));
        deliveries.put(id, updated);
        return updated;
    }

    public OperationalIncident reportIncident(UUID deliveryId, IncidentSeverity severity, String summary) {
        Delivery delivery = getDelivery(deliveryId);
        if (delivery.status().isTerminal()) {
            throw new ConflictException("Cannot report an incident for a terminal delivery");
        }
        OperationalIncident incident = new OperationalIncident(
                UUID.randomUUID(), deliveryId, severity, summary, false, Instant.now(clock), null);
        incidents.put(incident.id(), incident);
        return incident;
    }

    public OperationalIncident resolveIncident(UUID incidentId) {
        OperationalIncident incident = incidents.get(incidentId);
        if (incident == null) {
            throw new NotFoundException("Incident not found: " + incidentId);
        }
        if (incident.resolved()) {
            throw new ConflictException("Incident is already resolved");
        }
        OperationalIncident resolved = incident.resolve(Instant.now(clock));
        incidents.put(incidentId, resolved);
        return resolved;
    }

    public List<OperationalIncident> listIncidents(UUID deliveryId) {
        getDelivery(deliveryId);
        return incidents.values().stream()
                .filter(incident -> incident.deliveryId().equals(deliveryId))
                .sorted(Comparator.comparing(OperationalIncident::createdAt))
                .toList();
    }

    public DeliveryRisk assessRisk(UUID deliveryId) {
        Delivery delivery = getDelivery(deliveryId);
        Instant now = Instant.now(clock);
        long openIncidents = incidents.values().stream()
                .filter(incident -> incident.deliveryId().equals(deliveryId) && !incident.resolved())
                .count();
        boolean criticalIncident = incidents.values().stream()
                .anyMatch(incident -> incident.deliveryId().equals(deliveryId)
                        && !incident.resolved()
                        && incident.severity() == IncidentSeverity.CRITICAL);

        if (delivery.status().isTerminal()) {
            return new DeliveryRisk(deliveryId, RiskLevel.NONE, openIncidents, "Delivery is terminal");
        }
        if (now.isAfter(delivery.promisedAt()) || criticalIncident) {
            return new DeliveryRisk(deliveryId, RiskLevel.HIGH, openIncidents,
                    "Delivery is past its promised time or has a critical open incident");
        }
        if (Duration.between(now, delivery.promisedAt()).toHours() <= 4 || openIncidents > 0) {
            return new DeliveryRisk(deliveryId, RiskLevel.MEDIUM, openIncidents,
                    "Delivery is close to its promised time or has open incidents");
        }
        return new DeliveryRisk(deliveryId, RiskLevel.LOW, openIncidents, "No immediate operational risk detected");
    }

    public enum RiskLevel {
        NONE, LOW, MEDIUM, HIGH
    }

    public record DeliveryRisk(UUID deliveryId, RiskLevel level, long openIncidents, String reason) {
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String message) {
            super(message);
        }
    }

    public static class ConflictException extends RuntimeException {
        public ConflictException(String message) {
            super(message);
        }
    }
}
