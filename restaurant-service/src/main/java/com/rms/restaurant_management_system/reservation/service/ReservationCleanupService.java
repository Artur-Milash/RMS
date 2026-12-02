package com.rms.restaurant_management_system.reservation.service;

import com.rms.restaurant_management_system.reservation.model.Reservation;
import com.rms.restaurant_management_system.reservation.model.ReservationStatus;
import com.rms.restaurant_management_system.reservation.repo.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReservationCleanupService {

    private final ReservationRepository reservationRepository;

    public ReservationCleanupService(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public int cleanupExpiredReservations(int cutoffGraceHours) {
        if (cutoffGraceHours < 0) {
            throw new IllegalArgumentException("cutoffGraceHours must not be negative");
        }

        LocalDateTime cutoff = LocalDateTime.now().minusHours(cutoffGraceHours);
        int cancelled = 0;

        List<Reservation> pending = reservationRepository.findByStatusAndReservationTimeBefore(
                ReservationStatus.PENDING,
                cutoff
        );
        List<Reservation> confirmed = reservationRepository.findByStatusAndReservationTimeBefore(
                ReservationStatus.CONFIRMED,
                cutoff
        );

        for (Reservation reservation : pending) {
            reservation.setStatus(ReservationStatus.CANCELLED);
            cancelled++;
        }
        for (Reservation reservation : confirmed) {
            reservation.setStatus(ReservationStatus.CANCELLED);
            cancelled++;
        }

        return cancelled;
    }
}
