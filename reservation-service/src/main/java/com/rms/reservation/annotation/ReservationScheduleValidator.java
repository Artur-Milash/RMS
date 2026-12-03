package com.rms.reservation.annotation;

import com.rms.reservation.dto.ReservationRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDateTime;

public class ReservationScheduleValidator implements ConstraintValidator<ValidReservationSchedule, Object> {
    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        if (!(value instanceof ReservationRequest request) || request.reservationTime() == null) {
            return true;
        }

        LocalDateTime reservationTime = request.reservationTime();
        int hour = reservationTime.getHour();
        int minute = reservationTime.getMinute();
        boolean validTime = (minute == 0 || minute == 30)
                && hour >= 10
                && hour <= 21
                && (hour < 21 || minute <= 30);
        if (validTime) {
            return true;
        }

        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("reservationTime")
                .addConstraintViolation();
        return false;
    }
}
