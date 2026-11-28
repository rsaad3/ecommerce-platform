package com.ecommerce.order.service;

import com.ecommerce.order.dto.CreateOrderRequest;
import com.ecommerce.order.dto.OrderItemResponse;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.event.OrderCreatedPayload;
import com.ecommerce.order.event.OrderEventProducer;
import com.ecommerce.order.event.OrderItemPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderService {
    private static final Logger log =
            LoggerFactory.getLogger(OrderService.class);

    private final OrderPersistenceService persistenceService;
    private final OrderEventProducer eventProducer;

    public OrderService(
            OrderPersistenceService persistenceService, OrderEventProducer eventProducer) {

        this.persistenceService = persistenceService;
        this.eventProducer = eventProducer;
    }

    public OrderResponse createOrder(CreateOrderRequest request) {

        log.info("create order: {}", request.toString());
        // Step 1: Persist order with PENDING status
        Order order = persistenceService.createPendingOrder(request);

        List<OrderItemPayload> items =
                order.getItems()
                        .stream()
                        .map(item -> new OrderItemPayload(
                                item.getProductId(),
                                item.getQuantity()
                        ))
                        .toList();

        OrderCreatedPayload payload =
                new OrderCreatedPayload(items);

        eventProducer.publishOrderCreated(
                String.valueOf(order.getId()),
                payload
        ).join();


        log.info(
                "Order created and event published to create order inventory items. orderId={}",
                order.getId()
        );

        return toResponse(order);
    }


    public OrderResponse getOrder(String orderId) {

        Order order = persistenceService.getOrder(orderId);

        return toResponse(order);
    }

    public List<OrderResponse> getAllOrders() {

        return persistenceService.getAllOrders()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<OrderResponse> getCustomerOrders(Long customerId) {

        return persistenceService.getCustomerOrders(customerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private OrderResponse toResponse(Order order) {

        List<OrderItemResponse> items = order.getItems()
                .stream()
                .map(item -> new OrderItemResponse(
                        item.getProductId(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getLineTotal()
                ))
                .toList();

        return new OrderResponse(
                String.valueOf(order.getId()),
                order.getCustomerId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                items
        );
    }

    public void cancelOrder(String orderId) {

        Order order = persistenceService.getOrder(orderId);

        if (order.getStatus() == OrderStatus.CANCELLED) {
            return;
        }

        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Only confirmed orders can be cancelled."
            );
        }

        persistenceService.updateStatus(
                orderId,
                OrderStatus.CANCELLED
        );
    }
}