package com.ecommerce.inventory.event;

import java.time.Instant;

public record BusinessEvent<T>(
        String eventId,
        String eventType,
        String orderId,
        String correlationId,
        Instant occurredAt,
        T payload
) {
}