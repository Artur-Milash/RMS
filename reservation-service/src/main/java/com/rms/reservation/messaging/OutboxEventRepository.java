package com.rms.reservation.messaging;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
public class OutboxEventRepository {
    private final JdbcTemplate jdbcTemplate;

    public OutboxEventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void insert(OutboxEvent event, Instant occurredAt) {
        jdbcTemplate.update(
                """
                        INSERT INTO reservation_outbox_events
                            (event_id, event_type, aggregate_id, payload, occurred_at)
                        VALUES (?, ?, ?, ?, ?)
                        """,
                event.eventId(),
                event.eventType(),
                event.aggregateId(),
                event.payload(),
                Timestamp.from(occurredAt)
        );
    }

    public List<OutboxEvent> findUnpublished(int limit) {
        return jdbcTemplate.query(
                """
                        SELECT event_id, event_type, aggregate_id, payload
                        FROM reservation_outbox_events
                        WHERE published_at IS NULL
                        ORDER BY occurred_at, event_id
                        LIMIT ?
                        """,
                (resultSet, rowNumber) -> new OutboxEvent(
                        resultSet.getString("event_id"),
                        resultSet.getString("event_type"),
                        resultSet.getString("aggregate_id"),
                        resultSet.getString("payload")
                ),
                limit
        );
    }

    public void markPublished(String eventId) {
        jdbcTemplate.update(
                """
                        UPDATE reservation_outbox_events
                        SET published_at = CURRENT_TIMESTAMP, last_error = NULL
                        WHERE event_id = ? AND published_at IS NULL
                        """,
                eventId
        );
    }

    public void recordFailure(String eventId, String error) {
        jdbcTemplate.update(
                """
                        UPDATE reservation_outbox_events
                        SET attempts = attempts + 1, last_error = ?
                        WHERE event_id = ? AND published_at IS NULL
                        """,
                error,
                eventId
        );
    }
}
