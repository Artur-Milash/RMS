package com.rms.reservation.mapper;

import com.rms.reservation.dto.ReservationResponse;
import com.rms.reservation.model.Reservation;
import org.springframework.stereotype.Component;

@Component
public class ReservationMapper {
    public ReservationResponse toResponse(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getTableId(),
                reservation.getCustomerName(),
                reservation.getCustomerPhone(),
                reservation.getReservationTime(),
                reservation.getStatus()
        );
    }
}
