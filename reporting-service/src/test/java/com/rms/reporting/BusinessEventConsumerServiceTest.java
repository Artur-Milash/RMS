package com.rms.reporting;

import com.rms.reporting.repo.ConsumedBusinessEventRepository;
import com.rms.reporting.service.BusinessEventConsumerService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BusinessEventConsumerServiceTest {

    private static final String MESSAGE = """
            {
              "eventId": "769e90a5-9a9e-4e84-97e4-0b2d26bc722e",
              "eventType": "ORDER_CREATED",
              "aggregateId": "42",
              "occurredAt": "2026-12-01T10:00:00Z",
              "data": {"orderId": 42, "tableNumber": 3}
            }
            """;

    @Test
    void duplicateEventIsPersistedOnlyOnce() {
        ConsumedBusinessEventRepository repository = mock(ConsumedBusinessEventRepository.class);
        when(repository.insertIfAbsent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any()
        )).thenReturn(1, 0);
        BusinessEventConsumerService service = new BusinessEventConsumerService(repository, new ObjectMapper());

        assertTrue(service.consume(MESSAGE));
        assertFalse(service.consume(MESSAGE));

        verify(repository, org.mockito.Mockito.times(2)).insertIfAbsent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any()
        );
    }

    @Test
    void unsupportedEventIsNotPersisted() {
        ConsumedBusinessEventRepository repository = mock(ConsumedBusinessEventRepository.class);
        BusinessEventConsumerService service = new BusinessEventConsumerService(repository, new ObjectMapper());
        String message = MESSAGE.replace("ORDER_CREATED", "UNKNOWN");

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> service.consume(message)
        );
        verify(repository, org.mockito.Mockito.never()).insertIfAbsent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any()
        );
    }
}
