package com.rms.reservation.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class BusinessEventPublisher {
    private static final String EXCHANGE = "restaurant.business-events";

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public BusinessEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = new ObjectMapper();
    }

    @Async("sideEffectExecutor")
    public void publish(String eventType, Long aggregateId, Object data) {
        Map<String, Object> event = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", eventType,
                "aggregateId", aggregateId.toString(),
                "occurredAt", Instant.now().toString(),
                "data", data
        );
        try {
            rabbitTemplate.convertAndSend(EXCHANGE, eventType, objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize business event " + eventType, exception);
        }
    }
}
