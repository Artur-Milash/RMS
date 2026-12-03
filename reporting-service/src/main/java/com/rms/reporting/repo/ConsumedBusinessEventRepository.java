package com.rms.reporting.repo;

import com.rms.reporting.model.ConsumedBusinessEvent;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.time.LocalDateTime;

public interface ConsumedBusinessEventRepository extends JpaRepository<ConsumedBusinessEvent, String> {
    List<ConsumedBusinessEvent> findAllByOrderByReceivedAtDesc();

    @Modifying
    @Query(value = """
            INSERT INTO consumed_business_events
                (event_id, event_type, aggregate_id, occurred_at, payload, received_at)
            VALUES
                (:eventId, :eventType, :aggregateId, :occurredAt, :payload, :receivedAt)
            ON CONFLICT (event_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("eventId") String eventId,
            @Param("eventType") String eventType,
            @Param("aggregateId") String aggregateId,
            @Param("occurredAt") String occurredAt,
            @Param("payload") String payload,
            @Param("receivedAt") LocalDateTime receivedAt
    );
}
