package com.rms.reservation.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class BusinessEventPublisher {
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public BusinessEventPublisher(OutboxEventRepository outboxEventRepository) {
        this.outboxEventRepository = outboxEventRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(String eventType, Long aggregateId, Object data) {
        String eventId = UUID.randomUUID().toString();
        Instant occurredAt = Instant.now();
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("eventId", eventId);
        event.put("eventType", eventType);
        event.put("aggregateId", aggregateId.toString());
        event.put("occurredAt", occurredAt.toString());
        event.put("data", data);

        try {
            outboxEventRepository.insert(
                    new OutboxEvent(eventId, eventType, aggregateId.toString(), objectMapper.writeValueAsString(event)),
                    occurredAt
            );
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize business event " + eventType, exception);
        }
    }
}
