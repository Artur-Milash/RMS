package com.rms.reporting.dto;

import com.rms.reporting.model.ConsumedBusinessEvent;

import java.time.LocalDateTime;

public record ConsumedBusinessEventView(
        String eventId,
        String eventType,
        String aggregateId,
        String occurredAt,
        String payload,
        LocalDateTime receivedAt
) {
    public static ConsumedBusinessEventView from(ConsumedBusinessEvent event) {
        return new ConsumedBusinessEventView(
                event.getEventId(),
                event.getEventType(),
                event.getAggregateId(),
                event.getOccurredAt(),
                event.getPayload(),
                event.getReceivedAt()
        );
    }
}
