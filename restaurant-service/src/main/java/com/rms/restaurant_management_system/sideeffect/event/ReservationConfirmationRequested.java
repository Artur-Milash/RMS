package com.rms.restaurant_management_system.sideeffect.event;

import java.time.LocalDateTime;

public record ReservationConfirmationRequested(
        Long reservationId,
        String customerName,
        String customerPhone,
        LocalDateTime reservationTime,
        Integer tableNumber
) {
}
