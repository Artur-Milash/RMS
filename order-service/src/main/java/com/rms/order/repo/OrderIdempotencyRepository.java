package com.rms.order.repo;

import com.rms.order.model.OrderIdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderIdempotencyRepository extends JpaRepository<OrderIdempotencyRecord, Long> {
    Optional<OrderIdempotencyRecord> findByIdempotencyKeyAndUserKey(String idempotencyKey, String userKey);
}
