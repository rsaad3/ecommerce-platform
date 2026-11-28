package com.ecommerce.inventory.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.*;

@Component
public class KafkaEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(KafkaEventConsumer.class);

    private final ObjectMapper objectMapper;

    public KafkaEventConsumer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "${app.kafka.topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(ConsumerRecord<String, String> record) {

        try {

            JsonNode event = objectMapper.readTree(record.value());

            log.info(
                    "Kafka event received. topic={}, partition={}, offset={}, key={}",
                    record.topic(),
                    record.partition(),
                    record.offset(),
                    record.key()
            );

            log.info(
                    "Event details: eventId={}, eventType={}, message={}",
                    event.path("eventId").asText(),
                    event.path("eventType").asText(),
                    event.path("message").asText()
            );

        } catch (JsonProcessingException ex) {

            throw new IllegalArgumentException(
                    "Invalid JSON received from Kafka",
                    ex
            );
        }
    }
}