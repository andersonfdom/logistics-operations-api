package com.andersondom.logistics.events;

import java.util.concurrent.atomic.AtomicLong;

/** Small counter set that maps directly to Micrometer/Prometheus counters in production wiring. */
public final class EventMetrics {
    private final AtomicLong processed = new AtomicLong();
    private final AtomicLong duplicates = new AtomicLong();
    private final AtomicLong deadLettered = new AtomicLong();
    private final AtomicLong outboxPublished = new AtomicLong();
    void processed() { processed.incrementAndGet(); }
    void duplicate() { duplicates.incrementAndGet(); }
    void deadLettered() { deadLettered.incrementAndGet(); }
    void outboxPublished() { outboxPublished.incrementAndGet(); }
    public Snapshot snapshot() { return new Snapshot(processed.get(), duplicates.get(), deadLettered.get(), outboxPublished.get()); }
    public record Snapshot(long processed, long duplicates, long deadLettered, long outboxPublished) {}
}
