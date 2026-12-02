package com.rms.restaurant_management_system.integration.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rms.restaurant_management_system.integration.event.BusinessEventEnvelope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class OutboxEventService {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxEventService(OutboxEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void enqueue(String eventType, String routingKey, Long aggregateId, Object data) {
        UUID eventId = UUID.randomUUID();
        BusinessEventEnvelope envelope = new BusinessEventEnvelope(
                eventId,
                eventType,
                String.valueOf(aggregateId),
                Instant.now(),
                objectMapper.valueToTree(data)
        );
        try {
            repository.save(new OutboxEvent(
                    eventId,
                    eventType,
                    routingKey,
                    objectMapper.writeValueAsString(envelope)
            ));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize business event " + eventType, exception);
        }
    }
}
