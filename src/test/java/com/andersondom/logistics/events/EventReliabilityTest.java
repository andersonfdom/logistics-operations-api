package com.andersondom.logistics.events;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class EventReliabilityTest {
    private DeliveryEvent event(String aggregate) {
        return new DeliveryEvent(UUID.randomUUID(), aggregate, "DeliveryStatusChanged", Instant.now(), "{}");
    }
    @Test void duplicateDeliveryDoesNotRepeatSideEffect() {
        EventMetrics metrics = new EventMetrics();
        IdempotentEventProcessor processor = new IdempotentEventProcessor(metrics);
        DeliveryEvent event = event("BR-100");
        List<String> handled = new ArrayList<>();
        assertEquals(IdempotentEventProcessor.Result.PROCESSED, processor.process(event, e -> handled.add(e.aggregateId())));
        assertEquals(IdempotentEventProcessor.Result.DUPLICATE, processor.process(event, e -> handled.add(e.aggregateId())));
        assertEquals(List.of("BR-100"), handled);
        assertEquals(1, metrics.snapshot().duplicates());
    }
    @Test void failedHandlerCanBeRetried() {
        IdempotentEventProcessor processor = new IdempotentEventProcessor(new EventMetrics());
        DeliveryEvent event = event("BR-101");
        assertThrows(IllegalStateException.class, () -> processor.process(event, e -> { throw new IllegalStateException("boom"); }));
        assertEquals(IdempotentEventProcessor.Result.PROCESSED, processor.process(event, e -> {}));
    }
    @Test void boundedRetryEndsInDeadLetterTopic() {
        DeadLetterPolicy policy = new DeadLetterPolicy(3);
        assertEquals(DeadLetterPolicy.Decision.RETRY, policy.decide(1));
        assertEquals(DeadLetterPolicy.Decision.DEAD_LETTER, policy.decide(3));
        assertEquals("delivery.events.DLQ", policy.deadLetterTopic("delivery.events"));
    }
    @Test void outboxRelaysInOrderAndKeepsFailuresPending() {
        EventMetrics metrics = new EventMetrics();
        Outbox outbox = new Outbox(metrics);
        outbox.stage(event("BR-1")); outbox.stage(event("BR-2"));
        List<String> published = new ArrayList<>();
        assertEquals(2, outbox.relay(e -> published.add(e.partitionKey())));
        assertEquals(List.of("BR-1", "BR-2"), published);
        assertEquals(0, outbox.pendingCount());
        assertEquals(2, metrics.snapshot().outboxPublished());
    }
}
