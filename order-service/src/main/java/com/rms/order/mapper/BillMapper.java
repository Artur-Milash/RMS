package com.rms.order.mapper;

import com.rms.order.dto.BillResponse;
import com.rms.order.model.Bill;
import org.springframework.stereotype.Component;

@Component
public class BillMapper {
    public BillResponse toResponse(Bill bill) {
        return new BillResponse(
                bill.getId(),
                bill.getOrderId(),
                bill.getTotalAmount(),
                bill.getPaymentMethod(),
                bill.getPaymentTime(),
                bill.getStatus()
        );
    }
}
