package com.rms.reservation.annotation;

import com.rms.reservation.dto.ReservationRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationScheduleValidatorTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsTimesOutsideOpeningHoursWithFieldDetails() {
        ReservationRequest request = new ReservationRequest(
                1L,
                "Customer",
                "+380501234567",
                LocalDateTime.of(2099, 1, 1, 9, 15),
                null
        );

        var violations = validator.validate(request);

        assertEquals(1, violations.size());
        assertEquals("reservationTime", violations.iterator().next().getPropertyPath().toString());
        assertTrue(violations.iterator().next().getMessage().contains("opening hours"));
    }

    @Test
    void acceptsFutureHalfHourSlotsWithinOpeningHours() {
        ReservationRequest request = new ReservationRequest(
                1L,
                "Customer",
                "+380501234567",
                LocalDateTime.of(2099, 1, 1, 10, 30),
                null
        );

        assertTrue(validator.validate(request).isEmpty());
    }
}
