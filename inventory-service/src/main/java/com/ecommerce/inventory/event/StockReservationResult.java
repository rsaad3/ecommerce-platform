package com.ecommerce.inventory.event;

import java.util.List;

public record StockReservationResult(
        List<ReservedItem> items,
        String reason
) {

    public record ReservedItem(
            String productId,
            Integer quantity
    ) {
    }
}