package com.rms.restaurant_management_system.annotation;

import com.rms.restaurant_management_system.reservation.dto.ReservationCreateRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationScheduleValidatorTest {
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void acceptsReservationAtSupportedTime() {
        ReservationCreateRequest request = validRequest(LocalDateTime.now().plusDays(1).withHour(18).withMinute(30).withSecond(0).withNano(0));

        Set<ConstraintViolation<ReservationCreateRequest>> violations = validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    @Test
    void rejectsReservationOutsideOpeningHours() {
        ReservationCreateRequest request = validRequest(LocalDateTime.now().plusDays(1).withHour(9).withMinute(30).withSecond(0).withNano(0));

        Set<ConstraintViolation<ReservationCreateRequest>> violations = validator.validate(request);

        assertFalse(violations.isEmpty());
        assertEquals("Reservation time must be within opening hours (10:00-21:30) and start on an hour or half hour",
                violations.iterator().next().getMessage());
    }

    @Test
    void rejectsReservationWithoutHalfHourAlignment() {
        ReservationCreateRequest request = validRequest(LocalDateTime.now().plusDays(1).withHour(18).withMinute(15).withSecond(0).withNano(0));

        Set<ConstraintViolation<ReservationCreateRequest>> violations = validator.validate(request);

        assertFalse(violations.isEmpty());
    }

    private ReservationCreateRequest validRequest(LocalDateTime reservationTime) {
        return new ReservationCreateRequest(1L, "Anna", "+380501234567", reservationTime);
    }
}
