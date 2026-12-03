package com.rms.reservation.dto;

import com.rms.reservation.annotation.ValidReservationSchedule;
import com.rms.reservation.model.ReservationStatus;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@ValidReservationSchedule
public record ReservationRequest(
        @NotNull Long tableId,
        @NotBlank String customerName,
        @NotBlank String customerPhone,
        @NotNull @Future LocalDateTime reservationTime,
        ReservationStatus status
) {
}
