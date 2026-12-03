package com.rms.reporting.service;

import com.rms.reporting.repo.ConsumedBusinessEventRepository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class BusinessEventConsumerService {

    private static final Set<String> SUPPORTED_EVENT_TYPES = Set.of(
            "ORDER_CREATED",
            "RESERVATION_CONFIRMED",
            "BILL_PAID"
    );

    private final ConsumedBusinessEventRepository repository;
    private final ObjectMapper objectMapper;

    public BusinessEventConsumerService(
            ConsumedBusinessEventRepository repository,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public boolean consume(String message) {
        JsonNode event = parseEvent(message);
        String eventId = requiredText(event, "eventId");
        UUID.fromString(eventId);
        String eventType = requiredText(event, "eventType");
        if (!SUPPORTED_EVENT_TYPES.contains(eventType)) {
            throw new IllegalArgumentException("Unsupported business event type: " + eventType);
        }
        String aggregateId = requiredText(event, "aggregateId");
        String occurredAt = requiredText(event, "occurredAt");

        return repository.insertIfAbsent(
                eventId,
                eventType,
                aggregateId,
                occurredAt,
                message,
                LocalDateTime.now()
        ) == 1;
    }

    private JsonNode parseEvent(String message) {
        try {
            JsonNode event = objectMapper.readTree(message);
            if (event == null || !event.isObject()) {
                throw new IllegalArgumentException("Business event must be a JSON object");
            }
            return event;
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Business event is not valid JSON", exception);
        }
    }

    private String requiredText(JsonNode event, String field) {
        JsonNode value = event.get(field);
        if (value == null || value.isNull() || value.asText().isBlank()) {
            throw new IllegalArgumentException("Business event is missing " + field);
        }
        return value.asText();
    }
}
