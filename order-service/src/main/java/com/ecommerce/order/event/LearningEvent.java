package com.ecommerce.order.event;

import java.time.Instant;

public record LearningEvent(
        String eventId,
        String eventType,
        String message,
        Instant occurredAt
) {}