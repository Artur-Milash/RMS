package com.rms.reservation.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxEventRelay {
    private static final Logger log = LoggerFactory.getLogger(OutboxEventRelay.class);
    private static final int BATCH_SIZE = 100;

    private final OutboxEventRepository repository;
    private final BusinessEventTransport transport;

    public OutboxEventRelay(OutboxEventRepository repository, BusinessEventTransport transport) {
        this.repository = repository;
        this.transport = transport;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:1000}")
    public void publishPending() {
        for (OutboxEvent event : repository.findUnpublished(BATCH_SIZE)) {
            try {
                transport.publish(event);
            } catch (RuntimeException exception) {
                repository.recordFailure(event.eventId(), exception.toString());
                log.error("Failed to publish outbox event {}; it will be retried", event.eventId(), exception);
                continue;
            }
            repository.markPublished(event.eventId());
        }
    }
}
