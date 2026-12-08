package com.andersondom.logistics.api;

import com.andersondom.logistics.domain.Delivery;
import com.andersondom.logistics.domain.DeliveryStatus;
import com.andersondom.logistics.domain.IncidentSeverity;
import com.andersondom.logistics.domain.OperationalIncident;
import com.andersondom.logistics.service.LogisticsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class LogisticsController {

    private final LogisticsService service;

    public LogisticsController(LogisticsService service) {
        this.service = service;
    }

    @PostMapping("/deliveries")
    public ResponseEntity<Delivery> createDelivery(@Valid @RequestBody CreateDeliveryRequest request) {
        Delivery delivery = service.createDelivery(
                request.trackingCode(), request.originHub(), request.destinationCity(), request.promisedAt());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(delivery.id())
                .toUri();
        return ResponseEntity.created(location).body(delivery);
    }

    @GetMapping("/deliveries")
    public List<Delivery> listDeliveries(@RequestParam Optional<DeliveryStatus> status) {
        return service.listDeliveries(status);
    }

    @GetMapping("/deliveries/{id}")
    public Delivery getDelivery(@PathVariable UUID id) {
        return service.getDelivery(id);
    }

    @PatchMapping("/deliveries/{id}/status")
    public Delivery updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateStatusRequest request) {
        return service.updateStatus(id, request.status());
    }

    @GetMapping("/deliveries/{id}/risk")
    public LogisticsService.DeliveryRisk assessRisk(@PathVariable UUID id) {
        return service.assessRisk(id);
    }

    @PostMapping("/deliveries/{id}/incidents")
    public ResponseEntity<OperationalIncident> reportIncident(
            @PathVariable UUID id, @Valid @RequestBody CreateIncidentRequest request) {
        OperationalIncident incident = service.reportIncident(id, request.severity(), request.summary());
        return ResponseEntity.status(HttpStatus.CREATED).body(incident);
    }

    @GetMapping("/deliveries/{id}/incidents")
    public List<OperationalIncident> listIncidents(@PathVariable UUID id) {
        return service.listIncidents(id);
    }

    @PatchMapping("/incidents/{id}/resolve")
    public OperationalIncident resolveIncident(@PathVariable UUID id) {
        return service.resolveIncident(id);
    }

    public record CreateDeliveryRequest(
            @NotBlank @Size(max = 64) String trackingCode,
            @NotBlank @Size(max = 80) String originHub,
            @NotBlank @Size(max = 80) String destinationCity,
            @NotNull @Future Instant promisedAt
    ) {
    }

    public record UpdateStatusRequest(@NotNull DeliveryStatus status) {
    }

    public record CreateIncidentRequest(
            @NotNull IncidentSeverity severity,
            @NotBlank @Size(max = 300) String summary
    ) {
    }
}
