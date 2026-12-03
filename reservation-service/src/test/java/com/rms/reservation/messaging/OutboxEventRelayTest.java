package com.rms.reservation.messaging;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxEventRelayTest {
    @Test
    void failedPublishRemainsPendingAndIsRetried() {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        BusinessEventTransport transport = mock(BusinessEventTransport.class);
        OutboxEvent event = new OutboxEvent("event-1", "RESERVATION_CONFIRMED", "42", "{}");
        when(repository.findUnpublished(100)).thenAnswer(invocation -> List.of(event));
        doThrow(new IllegalStateException("broker unavailable"))
                .doNothing()
                .when(transport).publish(event);
        OutboxEventRelay relay = new OutboxEventRelay(repository, transport);

        relay.publishPending();

        verify(repository).recordFailure("event-1", "java.lang.IllegalStateException: broker unavailable");
        verify(repository, never()).markPublished("event-1");

        relay.publishPending();

        verify(repository).markPublished("event-1");
    }
}
