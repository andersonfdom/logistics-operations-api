package com.andersondom.logistics.events;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * At-least-once Kafka delivery made safe for the handler: a repeated eventId is
 * acknowledged as a duplicate instead of applying the side effect twice.
 * Portfolio scope keeps processed ids in memory; production must persist them
 * in the same transaction as the business update (unique constraint on event_id).
 */
public final class IdempotentEventProcessor {
    private final Set<UUID> processedIds = ConcurrentHashMap.newKeySet();
    private final EventMetrics metrics;
    public IdempotentEventProcessor(EventMetrics metrics) { this.metrics = metrics; }
    public Result process(DeliveryEvent event, Consumer<DeliveryEvent> handler) {
        if (!processedIds.add(event.eventId())) { metrics.duplicate(); return Result.DUPLICATE; }
        try { handler.accept(event); metrics.processed(); return Result.PROCESSED; }
        catch (RuntimeException failure) { processedIds.remove(event.eventId()); throw failure; }
    }
    public enum Result { PROCESSED, DUPLICATE }
}
