package com.andersondom.logistics.domain;

public enum DeliveryStatus {
    CREATED,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    DELAYED,
    CANCELLED;

    public boolean canTransitionTo(DeliveryStatus next) {
        return switch (this) {
            case CREATED -> next == IN_TRANSIT || next == DELAYED || next == CANCELLED;
            case IN_TRANSIT -> next == OUT_FOR_DELIVERY || next == DELAYED || next == CANCELLED;
            case OUT_FOR_DELIVERY -> next == DELIVERED || next == DELAYED;
            case DELAYED -> next == IN_TRANSIT || next == OUT_FOR_DELIVERY || next == CANCELLED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    public boolean isTerminal() {
        return this == DELIVERED || this == CANCELLED;
    }
}
