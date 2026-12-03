package com.rms.reservation.messaging;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BusinessEventPublisherTransactionTest {
    private JdbcTemplate jdbcTemplate;
    private TransactionTemplate transactionTemplate;
    private BusinessEventPublisher publisher;

    @BeforeEach
    void setUp() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:reservation-outbox-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("""
                CREATE TABLE reservation_outbox_events (
                    event_id VARCHAR(36) PRIMARY KEY,
                    event_type VARCHAR(100) NOT NULL,
                    aggregate_id VARCHAR(100) NOT NULL,
                    payload TEXT NOT NULL,
                    occurred_at TIMESTAMP NOT NULL,
                    published_at TIMESTAMP,
                    attempts INTEGER DEFAULT 0 NOT NULL,
                    last_error TEXT
                )
                """);
        transactionTemplate = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        publisher = new BusinessEventPublisher(new OutboxEventRepository(jdbcTemplate));
    }

    @Test
    void outboxRecordRollsBackWithBusinessTransaction() {
        assertThrows(IllegalStateException.class, () -> transactionTemplate.executeWithoutResult(status -> {
            publisher.publish("RESERVATION_CONFIRMED", 42L, Map.of("reservationId", 42));
            throw new IllegalStateException("rollback");
        }));

        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reservation_outbox_events", Integer.class));
    }

    @Test
    void outboxRecordCommitsWithBusinessTransaction() {
        transactionTemplate.executeWithoutResult(status ->
                publisher.publish("RESERVATION_CONFIRMED", 42L, Map.of("reservationId", 42))
        );

        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reservation_outbox_events", Integer.class));
    }
}
