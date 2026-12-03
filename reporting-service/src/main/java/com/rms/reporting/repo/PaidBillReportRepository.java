package com.rms.reporting.repo;

import com.rms.reporting.model.PaidBillReport;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface PaidBillReportRepository extends JpaRepository<PaidBillReport, Long> {

    List<PaidBillReport> findAllByPaymentTimeBetween(LocalDateTime from, LocalDateTime to);

    @Modifying
    @Query(value = """
            INSERT INTO reported_paid_bills (bill_id, total_amount, payment_time)
            VALUES (:billId, :amount, :paymentTime)
            ON CONFLICT (bill_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("billId") long billId,
            @Param("amount") BigDecimal amount,
            @Param("paymentTime") LocalDateTime paymentTime
    );
}
