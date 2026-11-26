package com.rms.restaurant_management_system.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = ReservationScheduleValidator.class)
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidReservationSchedule {
    String message() default "Reservation time must be within opening hours (10:00-21:30) and start on an hour or half hour";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
