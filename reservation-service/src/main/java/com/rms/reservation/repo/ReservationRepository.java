package com.rms.reservation.repo;

import com.rms.reservation.model.Reservation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findByTableId(Long tableId);
    List<Reservation> findByTableIdAndReservationTimeBetween(
            Long tableId,
            LocalDateTime start,
            LocalDateTime end
    );
}
