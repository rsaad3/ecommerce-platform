package com.ecommerce.order.event;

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
public class OrderEventProducer {

    private static final Logger log =
            LoggerFactory.getLogger(OrderEventProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;

    private final ObjectMapper objectMapper;

    @Value("${app.kafka.order-topic}")
    private String orderTopic;

    public OrderEventProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public CompletableFuture<?> publishOrderCreated(
            String orderId,
            OrderCreatedPayload payload) {

        String correlationId = "order-" + orderId;

        BusinessEvent<OrderCreatedPayload> event =
                new BusinessEvent<>(
                        UUID.randomUUID().toString(),
                        "ORDER_CREATED",
                        orderId,
                        correlationId,
                        Instant.now(),
                        payload
                );

        try {
            String message = objectMapper.writeValueAsString(event);

            return kafkaTemplate.send(
                    orderTopic,
                    orderId,
                    message
            ).whenComplete((result, exception) -> {

                if (exception != null) {
                    log.error(
                            "Failed to publish ORDER_CREATED for order {}",
                            orderId,
                            exception
                    );
                } else {
                    log.info(
                            "Published ORDER_CREATED orderId={}, partition={}, offset={}",
                            orderId,
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset()
                    );
                }
            });

        } catch (JsonProcessingException exception) {

            return CompletableFuture.failedFuture(exception);
        }
    }
}