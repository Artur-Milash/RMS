package com.rms.reporting;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface BillRepository extends JpaRepository<Bill, Long> {
    List<Bill> findByStatusAndPaymentTimeBetween(
            BillStatus status,
            LocalDateTime from,
            LocalDateTime to
    );
}
