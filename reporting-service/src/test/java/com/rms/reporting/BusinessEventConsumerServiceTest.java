package com.rms.reporting;

import com.rms.reporting.repo.ConsumedBusinessEventRepository;
import com.rms.reporting.repo.PaidBillReportRepository;
import com.rms.reporting.service.BusinessEventConsumerService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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

    private static final String BILL_PAID_MESSAGE = """
            {
              "eventId": "2e5b46d2-caf3-4f82-b2dd-19f83b3a31f0",
              "eventType": "BILL_PAID",
              "aggregateId": "9",
              "occurredAt": "2026-12-01T10:00:00Z",
              "data": {
                "billId": 9,
                "amount": "45.50",
                "paymentTime": "2026-12-01T10:00:00"
              }
            }
            """;

    @Test
    void duplicateEventIsPersistedOnlyOnce() {
        ConsumedBusinessEventRepository repository = mock(ConsumedBusinessEventRepository.class);
        PaidBillReportRepository paidBillReportRepository = mock(PaidBillReportRepository.class);
        when(repository.insertIfAbsent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any()
        )).thenReturn(1, 0);
        BusinessEventConsumerService service = new BusinessEventConsumerService(
                repository,
                paidBillReportRepository,
                new ObjectMapper()
        );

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
        PaidBillReportRepository paidBillReportRepository = mock(PaidBillReportRepository.class);
        BusinessEventConsumerService service = new BusinessEventConsumerService(
                repository,
                paidBillReportRepository,
                new ObjectMapper()
        );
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
        verify(paidBillReportRepository, never()).insertIfAbsent(
                anyLong(),
                any(BigDecimal.class),
                any(LocalDateTime.class)
        );
    }

    @Test
    void billPaidEventIsProjectedIntoReportingStorage() {
        ConsumedBusinessEventRepository repository = mock(ConsumedBusinessEventRepository.class);
        PaidBillReportRepository paidBillReportRepository = mock(PaidBillReportRepository.class);
        when(repository.insertIfAbsent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any()
        )).thenReturn(1);
        BusinessEventConsumerService service = new BusinessEventConsumerService(
                repository,
                paidBillReportRepository,
                new ObjectMapper()
        );

        assertTrue(service.consume(BILL_PAID_MESSAGE));

        verify(paidBillReportRepository).insertIfAbsent(
                eq(9L),
                eq(new BigDecimal("45.50")),
                eq(LocalDateTime.parse("2026-12-01T10:00:00"))
        );
    }

    @Test
    void duplicateBillPaidEventDoesNotCreateAnotherProjection() {
        ConsumedBusinessEventRepository repository = mock(ConsumedBusinessEventRepository.class);
        PaidBillReportRepository paidBillReportRepository = mock(PaidBillReportRepository.class);
        when(repository.insertIfAbsent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any()
        )).thenReturn(1, 0);
        BusinessEventConsumerService service = new BusinessEventConsumerService(
                repository,
                paidBillReportRepository,
                new ObjectMapper()
        );

        assertTrue(service.consume(BILL_PAID_MESSAGE));
        assertFalse(service.consume(BILL_PAID_MESSAGE));

        verify(paidBillReportRepository, times(1)).insertIfAbsent(
                anyLong(),
                any(BigDecimal.class),
                any(LocalDateTime.class)
        );
    }
}
