package com.rms.reservation.messaging;

public record OutboxEvent(String eventId, String eventType, String aggregateId, String payload) {
}
