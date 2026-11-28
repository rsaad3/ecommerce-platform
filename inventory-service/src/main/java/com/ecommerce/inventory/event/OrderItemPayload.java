package com.ecommerce.inventory.event;

public record OrderItemPayload(
        String productId,
//        String orderId,
        Integer quantity
) {
}