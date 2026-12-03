package com.rms.order.messaging;

public interface BusinessEventTransport {
    void publish(OutboxEvent event);
}
