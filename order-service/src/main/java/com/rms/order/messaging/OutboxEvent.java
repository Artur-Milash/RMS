package com.rms.order.messaging;

public record OutboxEvent(String eventId, String eventType, String aggregateId, String payload) {
}
