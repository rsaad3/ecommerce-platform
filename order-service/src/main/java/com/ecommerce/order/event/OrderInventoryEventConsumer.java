package com.ecommerce.order.event;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class OrderInventoryEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(OrderInventoryEventConsumer.class);

    private final ObjectMapper objectMapper;

    private final OrderInventoryEventHandler eventHandler;

    public OrderInventoryEventConsumer(ObjectMapper objectMapper, OrderInventoryEventHandler eventHandler) {
        this.objectMapper = objectMapper;
        this.eventHandler = eventHandler;
    }

    @KafkaListener(
            topics = "${app.kafka.inventory-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(
            String message,
            Acknowledgment acknowledgment) {

        try {
            BusinessEvent<StockReservationResult> event =
                    objectMapper.readValue(
                            message,
                            new TypeReference<>() {
                            }
                    );

            eventHandler.handle(event);

            acknowledgment.acknowledge();

        } catch (Exception exception) {

            log.error(
                    "Failed to process inventory event",
                    exception
            );

            throw new RuntimeException(
                    "Inventory event processing failed",
                    exception
            );
        }
    }
}