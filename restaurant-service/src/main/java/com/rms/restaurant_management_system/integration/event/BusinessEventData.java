package com.rms.restaurant_management_system.integration.event;

public final class BusinessEventData {

    private BusinessEventData() {
    }

    public record OrderCreated(Long orderId, Integer tableNumber, String createdAt) {
    }

    public record ReservationConfirmed(
            Long reservationId,
            String customerName,
            Integer tableNumber,
            String reservationTime
    ) {
    }

    public record BillPaid(
            Long billId,
            Long orderId,
            String amount,
            String paymentMethod,
            String paymentTime
    ) {
    }
}
