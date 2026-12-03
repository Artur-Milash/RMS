package com.rms.order.dto;

import com.rms.order.model.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public class BillRequests {
    public record Create(
            @NotNull Long orderId,
            @NotNull PaymentMethod paymentMethod
    ) {
    }
}
