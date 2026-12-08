package com.andersondom.logistics.service;

import com.andersondom.logistics.domain.Delivery;
import com.andersondom.logistics.domain.DeliveryStatus;
import com.andersondom.logistics.domain.IncidentSeverity;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LogisticsServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-08T12:00:00Z");

    private LogisticsService service() {
        return new LogisticsService(Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createsDeliveryAndRejectsDuplicateTrackingCode() {
        LogisticsService service = service();
        Delivery delivery = service.createDelivery("BR-100", "Londrina Hub", "Curitiba", NOW.plusSeconds(86400));

        assertEquals(DeliveryStatus.CREATED, delivery.status());
        assertThrows(LogisticsService.ConflictException.class,
                () -> service.createDelivery("br-100", "Other Hub", "São Paulo", NOW.plusSeconds(86400)));
    }

    @Test
    void enforcesValidStatusTransitions() {
        LogisticsService service = service();
        Delivery delivery = service.createDelivery("BR-200", "Londrina Hub", "Maringá", NOW.plusSeconds(86400));

        assertThrows(LogisticsService.ConflictException.class,
                () -> service.updateStatus(delivery.id(), DeliveryStatus.DELIVERED));
        assertEquals(DeliveryStatus.IN_TRANSIT,
                service.updateStatus(delivery.id(), DeliveryStatus.IN_TRANSIT).status());
    }

    @Test
    void criticalIncidentRaisesRiskToHigh() {
        LogisticsService service = service();
        Delivery delivery = service.createDelivery("BR-300", "Londrina Hub", "Ponta Grossa", NOW.plusSeconds(86400));
        service.reportIncident(delivery.id(), IncidentSeverity.CRITICAL, "Vehicle unavailable");

        LogisticsService.DeliveryRisk risk = service.assessRisk(delivery.id());

        assertEquals(LogisticsService.RiskLevel.HIGH, risk.level());
        assertEquals(1, risk.openIncidents());
    }

    @Test
    void resolvedIncidentNoLongerRaisesRisk() {
        LogisticsService service = service();
        Delivery delivery = service.createDelivery("BR-400", "Londrina Hub", "Cascavel", NOW.plusSeconds(86400));
        var incident = service.reportIncident(delivery.id(), IncidentSeverity.HIGH, "Route congestion");
        service.resolveIncident(incident.id());

        assertEquals(LogisticsService.RiskLevel.LOW, service.assessRisk(delivery.id()).level());
    }
}
