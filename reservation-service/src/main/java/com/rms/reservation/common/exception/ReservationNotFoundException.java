package com.rms.reservation.common.exception;

import com.rms.reservation.model.Reservation;

public class ReservationNotFoundException extends RuntimeException {
    public ReservationNotFoundException(Long id) {
        super("Reservation not found: " + id);
    }
}
