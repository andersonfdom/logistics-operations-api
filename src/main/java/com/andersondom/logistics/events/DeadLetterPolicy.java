package com.andersondom.logistics.events;

/** Bounded retry decision: after maxAttempts the record goes to the DLQ topic with the failure reason. */
public record DeadLetterPolicy(int maxAttempts) {
    public DeadLetterPolicy { if (maxAttempts < 1) throw new IllegalArgumentException("maxAttempts must be >= 1"); }
    public Decision decide(int attempt) { return attempt >= maxAttempts ? Decision.DEAD_LETTER : Decision.RETRY; }
    public String deadLetterTopic(String topic) { return topic + ".DLQ"; }
    public enum Decision { RETRY, DEAD_LETTER }
}
