package com.ecommerce.order.event;

public record OrderItemPayload(
        String productId,
//        String orderId,
        Integer quantity
) {
}