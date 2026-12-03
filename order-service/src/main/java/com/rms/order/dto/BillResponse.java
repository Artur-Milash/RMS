package com.rms.order.dto;

import com.rms.order.model.BillStatus;
import com.rms.order.model.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BillResponse(
        Long id,
        Long orderId,
        BigDecimal totalAmount,
        PaymentMethod paymentMethod,
        LocalDateTime paymentTime,
        BillStatus status
) {
}
