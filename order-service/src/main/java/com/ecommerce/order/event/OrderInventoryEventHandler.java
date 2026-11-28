package com.ecommerce.order.event;

import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderInventoryEventHandler {

    private static final Logger log =
            LoggerFactory.getLogger(OrderInventoryEventHandler.class);

    private final OrderRepository orderRepository;

    public OrderInventoryEventHandler(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional
    public void handle(
            BusinessEvent<StockReservationResult> event) {

        Order order = orderRepository.findById(event.orderId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Order not found: " + event.orderId()
                        )
                );

        if (order.getStatus() != OrderStatus.PENDING) {
            log.info(
                    "Ignoring duplicate or late event for order {}",
                    order.getId()
            );
            return;
        }

        switch (event.eventType()) {

            case "STOCK_RESERVED" ->
                    order.setStatus(OrderStatus.CONFIRMED);

            case "STOCK_RESERVATION_FAILED" ->
                    order.setStatus(OrderStatus.FAILED);

            default -> throw new IllegalArgumentException(
                    "Unsupported inventory event: " + event.eventType()
            );
        }

        orderRepository.save(order);
    }
}