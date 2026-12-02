package com.rms.restaurant_management_system.integration.event;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

public record BusinessEventEnvelope(
        UUID eventId,
        String eventType,
        String aggregateId,
        Instant occurredAt,
        JsonNode data
) {
}
