package com.ecommerce.order.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

@Service
public class KafkaEventProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public KafkaEventProducer(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            @Value("${app.kafka.topic}") String topic) {

        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    public CompletableFuture<?> publish(String message) {

        String eventId = UUID.randomUUID().toString();

        LearningEvent event = new LearningEvent(
                eventId,
                "LEARNING_EVENT",
                message,
                Instant.now()
        );

        try {

            String eventJson = objectMapper.writeValueAsString(event);

            return kafkaTemplate
                    .send(topic, eventId, eventJson)
                    .whenComplete((result, exception) -> {

                        if (exception != null) {
                            System.err.println(
                                    "Kafka publish failed: " +
                                            exception.getMessage()
                            );
                            return;
                        }

                        System.out.println(
                                "Event published successfully. " +
                                        "Topic: " + result.getRecordMetadata().topic() +
                                        ", Partition: " + result.getRecordMetadata().partition() +
                                        ", Offset: " + result.getRecordMetadata().offset()
                        );
                    });

        } catch (JsonProcessingException ex) {

            return CompletableFuture.failedFuture(ex);
        }
    }
}