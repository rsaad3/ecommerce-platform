package com.ecommerce.inventory.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Component
public class InventoryEventProducer {

    private static final Logger log =
            LoggerFactory.getLogger(
                    InventoryEventProducer.class
            );

    private final KafkaTemplate<String, String> kafkaTemplate;

    private final ObjectMapper objectMapper;

    @Value("${app.kafka.inventory-topic}")
    private String inventoryTopic;

    public InventoryEventProducer(KafkaTemplate<String, String> kafkaTemplate,
                                  ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public CompletableFuture<?> publish(
            String eventType,
            String orderId,
            String correlationId,
            Object payload) {

        try {
            BusinessEvent<Object> event = new BusinessEvent<>(
                    UUID.randomUUID().toString(),
                    eventType,
                    orderId,
                    correlationId,
                    Instant.now(),
                    payload
            );

            String message = objectMapper.writeValueAsString(event);

            return kafkaTemplate.send(
                    inventoryTopic,
                    orderId,
                    message
            ).whenComplete((result, exception) -> {

                if (exception != null) {
                    log.error(
                            "Failed to publish event {} for order {}",
                            eventType,
                            orderId,
                            exception
                    );
                } else {
                    log.info(
                            "Published event={}, orderId={}, partition={}, offset={}",
                            eventType,
                            orderId,
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset()
                    );
                }
            });

        } catch (JsonProcessingException exception) {

            log.error("Failed to serialize inventory event", exception);

            return CompletableFuture.failedFuture(exception);
        }
    }
}