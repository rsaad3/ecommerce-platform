package com.ecommerce.inventory.event;

import java.util.List;

public record OrderCreatedPayload(
        List<OrderItemPayload> items
) {
}