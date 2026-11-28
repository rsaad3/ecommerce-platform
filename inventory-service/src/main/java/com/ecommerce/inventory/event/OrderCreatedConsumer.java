package com.ecommerce.inventory.event;

import com.ecommerce.inventory.exception.StockUnavailableException;

import com.ecommerce.inventory.service.StockReservationService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class OrderCreatedConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(
                    OrderCreatedConsumer.class
            );

    private final ObjectMapper objectMapper;

    private final StockReservationService reservationService;

    private final InventoryEventProducer eventProducer;

    public OrderCreatedConsumer(ObjectMapper objectMapper, StockReservationService reservationService, InventoryEventProducer eventProducer) {
        this.objectMapper = objectMapper;
        this.reservationService = reservationService;
        this.eventProducer = eventProducer;
    }

    @KafkaListener(
            topics = "${app.kafka.order-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(
            String message,
            Acknowledgment acknowledgment) {

        try {
            BusinessEvent<OrderCreatedPayload> event =
                    objectMapper.readValue(
                            message,
                            new TypeReference<>() {
                            }
                    );

            log.info(
                    "Received OrderCreated event. orderId={}, eventId={}",
                    event.orderId(),
                    event.eventId()
            );

            StockReservationResult result =
                    reservationService.reserveOrder(
                            event.orderId(),
                            event.payload()
                    );

            eventProducer.publish(
                    "STOCK_RESERVED",
                    event.orderId(),
                    event.correlationId(),
                    result
            ).join();

            acknowledgment.acknowledge();

        } catch (StockUnavailableException exception) {

            log.warn(
                    "Stock reservation failed. Reason={}",
                    exception.getMessage()
            );

            StockReservationResult failure =
                    new StockReservationResult(
                            java.util.List.of(),
                            exception.getMessage()
                    );

            eventProducer.publish(
                    "STOCK_RESERVATION_FAILED",
                    extractOrderId(message),
                    extractCorrelationId(message),
                    failure
            ).join();

            acknowledgment.acknowledge();

        } catch (Exception exception) {

            log.error(
                    "Unexpected error while processing OrderCreated",
                    exception
            );

            throw new RuntimeException(
                    "Failed to process OrderCreated event",
                    exception
            );
        }
    }

    private String extractOrderId(String message) {
        try {
            BusinessEvent<OrderCreatedPayload> event =
                    objectMapper.readValue(
                            message,
                            new TypeReference<>() {
                            }
                    );
            return event.orderId();
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "Cannot extract orderId from event",
                    exception
            );
        }
    }

    private String extractCorrelationId(String message) {
        try {
            BusinessEvent<OrderCreatedPayload> event =
                    objectMapper.readValue(
                            message,
                            new TypeReference<>() {
                            }
                    );
            return event.correlationId();
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "Cannot extract correlationId from event",
                    exception
            );
        }
    }
}