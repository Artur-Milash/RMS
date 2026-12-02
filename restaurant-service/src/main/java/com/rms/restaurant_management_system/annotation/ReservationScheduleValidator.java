package com.rms.restaurant_management_system.annotation;

import com.rms.restaurant_management_system.reservation.dto.ReservationCreateRequest;
import com.rms.restaurant_management_system.reservation.dto.ReservationUpdateRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDateTime;

public class ReservationScheduleValidator implements ConstraintValidator<ValidReservationSchedule, Object> {
    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }

        LocalDateTime reservationTime;
        if (value instanceof ReservationCreateRequest request) {
            reservationTime = request.reservationTime();
        } else if (value instanceof ReservationUpdateRequest request) {
            reservationTime = request.reservationTime();
        } else {
            return true;
        }

        if (reservationTime == null) {
            return true;
        }

        int minute = reservationTime.getMinute();
        int hour = reservationTime.getHour();
        boolean validMinute = minute == 0 || minute == 30;
        boolean validHour = hour >= 10 && hour <= 21;
        boolean validLastSlot = hour < 21 || minute <= 30;

        if (validMinute && validHour && validLastSlot) {
            return true;
        }

        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("reservationTime")
                .addConstraintViolation();
        return false;
    }
}
