package com.rms.reservation.dto;

import com.rms.reservation.model.Reservation;
import com.rms.reservation.model.ReservationStatus;

import java.time.LocalDateTime;

public record ReservationResponse(
        Long id,
        Long tableId,
        String customerName,
        String customerPhone,
        LocalDateTime reservationTime,
        ReservationStatus status
) {
}
