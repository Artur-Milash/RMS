package com.rms.restaurant_management_system.sideeffect.event;

import com.rms.restaurant_management_system.bill.model.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReceiptPdfRequested(
        Long billId,
        Long orderId,
        BigDecimal totalAmount,
        PaymentMethod paymentMethod,
        LocalDateTime paymentTime
) {
}
