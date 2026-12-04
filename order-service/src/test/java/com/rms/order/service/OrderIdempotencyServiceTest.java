package com.rms.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.rms.order.dto.OrderResponses;
import com.rms.order.model.OrderIdempotencyRecord;
import com.rms.order.model.OrderStatus;
import com.rms.order.repo.OrderIdempotencyRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class OrderIdempotencyServiceTest {
    private OrderIdempotencyRepository repository;
    private JdbcTemplate jdbcTemplate;
    private OrderIdempotencyService service;

    @BeforeEach
    void setUp() {
        repository = mock(OrderIdempotencyRepository.class);
        jdbcTemplate = mock(JdbcTemplate.class);
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        service = new OrderIdempotencyService(repository, objectMapper, jdbcTemplate);
    }

    @Test
    void repeatedRequestReturnsStoredResponseWithoutRepeatingOperation() throws Exception {
        OrderResponses.Order response = new OrderResponses.Order(
                10L,
                2L,
                3L,
                LocalDateTime.now(),
                OrderStatus.OPEN,
                List.of()
        );
        OrderIdempotencyRecord record = new OrderIdempotencyRecord();
        record.setHttpStatus(201);
        record.setResponseBody(new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .writeValueAsString(response));
        when(repository.findByIdempotencyKeyAndUserKey("key-1", "user-1"))
                .thenReturn(Optional.of(record));
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(0);

        OrderIdempotencyService.CachedOrder result =
                service.execute("key-1", "user-1", () -> response);

        assertEquals(201, result.status());
        assertEquals(response.id(), result.response().id());
        verify(repository).findByIdempotencyKeyAndUserKey("key-1", "user-1");
        verify(jdbcTemplate, times(1)).update(anyString(), any(Object[].class));
    }

    @Test
    void failedOperationDoesNotStoreResponse() {
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(1);

        assertThrows(RuntimeException.class, () -> service.execute(
                "key-2",
                "user-2",
                () -> {
                    throw new RuntimeException("service unavailable");
                }
        ));

        verify(jdbcTemplate, times(1)).update(anyString(), any(Object[].class));
    }

    @Test
    void firstRequestClaimsKeyBeforeCreatingAndStoresResponse() {
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(1, 1);
        OrderResponses.Order response = new OrderResponses.Order(
                11L,
                2L,
                3L,
                LocalDateTime.now(),
                OrderStatus.OPEN,
                List.of()
        );

        OrderIdempotencyService.CachedOrder result =
                service.execute("key-3", "user-3", () -> response);

        assertEquals(201, result.status());
        assertEquals(response.id(), result.response().id());
        verify(jdbcTemplate, times(2)).update(anyString(), any(Object[].class));
        verify(repository, never()).findByIdempotencyKeyAndUserKey(anyString(), anyString());
    }
}
