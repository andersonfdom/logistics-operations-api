package com.andersondom.logistics.events;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Transactional outbox pattern, portfolio scope: events are staged with the
 * business change and relayed afterwards, so a crash cannot commit the
 * database change and lose the Kafka message (or publish without committing).
 * Production version: outbox table in the same DB transaction + polling/CDC relay.
 */
public final class Outbox {
    private final List<DeliveryEvent> pending = new ArrayList<>();
    private final EventMetrics metrics;
    public Outbox(EventMetrics metrics) { this.metrics = metrics; }
    public synchronized void stage(DeliveryEvent event) { pending.add(event); }
    public synchronized int pendingCount() { return pending.size(); }
    /** Publishes in staging order; stops at the first failure so ordering per aggregate is preserved. */
    public synchronized int relay(Consumer<DeliveryEvent> publisher) {
        int published = 0;
        while (!pending.isEmpty()) {
            DeliveryEvent next = pending.get(0);
            publisher.accept(next);
            pending.remove(0); metrics.outboxPublished(); published++;
        }
        return published;
    }
}
