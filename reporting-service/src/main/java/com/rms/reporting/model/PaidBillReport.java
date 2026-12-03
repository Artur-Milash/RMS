package com.rms.reporting.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "reported_paid_bills")
public class PaidBillReport {

    @Id
    @Column(name = "bill_id")
    private Long billId;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "payment_time", nullable = false)
    private LocalDateTime paymentTime;

    protected PaidBillReport() {
    }

    public PaidBillReport(Long billId, BigDecimal totalAmount, LocalDateTime paymentTime) {
        this.billId = billId;
        this.totalAmount = totalAmount;
        this.paymentTime = paymentTime;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }
}
