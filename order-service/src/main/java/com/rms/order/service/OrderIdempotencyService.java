package com.rms.order.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rms.order.dto.OrderResponses;
import com.rms.order.model.OrderIdempotencyRecord;
import com.rms.order.repo.OrderIdempotencyRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.function.Supplier;

@Service
public class OrderIdempotencyService {
    private final OrderIdempotencyRepository repository;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;

    public OrderIdempotencyService(
            OrderIdempotencyRepository repository,
            ObjectMapper objectMapper,
            JdbcTemplate jdbcTemplate
    ) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public CachedOrder execute(
            String idempotencyKey,
            String userKey,
            Supplier<OrderResponses.Order> operation
    ) {
        int claimCreated = jdbcTemplate.update(
                """
                        INSERT INTO order_idempotency_records
                            (idempotency_key, user_key, http_status, response_body, created_at)
                        VALUES (?, ?, NULL, NULL, CURRENT_TIMESTAMP)
                        ON CONFLICT (idempotency_key, user_key) DO NOTHING
                        """,
                idempotencyKey,
                userKey
        );
        if (claimCreated == 0) {
            return repository.findByIdempotencyKeyAndUserKey(idempotencyKey, userKey)
                    .map(this::fromRecord)
                    .orElseThrow(() -> new IllegalStateException(
                            "Idempotency record was not available after the existing request completed"
                    ));
        }

        OrderResponses.Order response = operation.get();
        String body = serialize(response);
        int updated = jdbcTemplate.update(
                """
                        UPDATE order_idempotency_records
                        SET http_status = ?, response_body = ?
                        WHERE idempotency_key = ? AND user_key = ?
                        """,
                201,
                body,
                idempotencyKey,
                userKey
        );
        if (updated != 1) {
            throw new IllegalStateException("Could not save the idempotent order response");
        }
        return new CachedOrder(201, response);
    }

    private CachedOrder fromRecord(OrderIdempotencyRecord record) {
        try {
            OrderResponses.Order response =
                    objectMapper.readValue(record.getResponseBody(), OrderResponses.Order.class);
            return new CachedOrder(record.getHttpStatus(), response);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not deserialize cached order response", exception);
        }
    }

    private String serialize(OrderResponses.Order response) {
        try {
            return objectMapper.writeValueAsString(response);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize order response", exception);
        }
    }

    public record CachedOrder(int status, OrderResponses.Order response) {
    }
}
