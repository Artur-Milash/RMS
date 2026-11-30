package com.rms.restaurant_management_system.reservation.dto;

import com.rms.restaurant_management_system.annotation.ValidReservationSchedule;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@ValidReservationSchedule
public record ReservationCreateRequest(

        @NotNull
        Long tableId,

        @NotBlank
        String customerName,

        @NotBlank
        String customerPhone,

        @NotNull
        @Future
        @Schema(
                description = "Future reservation time during opening hours, on the hour or half-hour",
                example = "2030-05-20T18:00:00"
        )
        LocalDateTime reservationTime
) {
}
