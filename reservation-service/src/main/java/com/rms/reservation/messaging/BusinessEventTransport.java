package com.rms.reservation.messaging;

public interface BusinessEventTransport {
    void publish(OutboxEvent event);
}
