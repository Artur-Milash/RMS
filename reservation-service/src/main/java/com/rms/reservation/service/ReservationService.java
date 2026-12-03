package com.rms.reservation.service;

import com.rms.reservation.common.exception.ReservationNotFoundException;
import com.rms.reservation.common.exception.ReservationConflictException;
import com.rms.reservation.dto.ReservationRequest;
import com.rms.reservation.integration.client.RestaurantClient;
import com.rms.reservation.model.Reservation;
import com.rms.reservation.model.ReservationStatus;
import com.rms.reservation.messaging.BusinessEventPublisher;
import com.rms.reservation.repo.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReservationService {
    private final ReservationRepository repository;
    private final RestaurantClient restaurantClient;
    private final BusinessEventPublisher eventPublisher;

    public ReservationService(
            ReservationRepository repository,
            RestaurantClient restaurantClient,
            BusinessEventPublisher eventPublisher
    ) {
        this.repository = repository;
        this.restaurantClient = restaurantClient;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<Reservation> getAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Reservation> getByTable(Long tableId) {
        return repository.findByTableId(tableId);
    }

    @Transactional(readOnly = true)
    public Reservation getById(Long id) {
        return repository.findById(id).orElseThrow(() -> new ReservationNotFoundException(id));
    }

    @Transactional
    public Reservation create(ReservationRequest request) {
        restaurantClient.getTable(request.tableId());
        boolean alreadyReserved = repository.findByTableIdAndReservationTimeBetween(
                        request.tableId(),
                        request.reservationTime().minusHours(2),
                        request.reservationTime().plusHours(2)
                ).stream()
                .anyMatch(reservation -> reservation.getStatus() == ReservationStatus.PENDING
                        || reservation.getStatus() == ReservationStatus.CONFIRMED);
        if (alreadyReserved) {
            throw new ReservationConflictException("Table is already reserved");
        }

        Reservation reservation = new Reservation();
        reservation.setTableId(request.tableId());
        reservation.setCustomerName(request.customerName());
        reservation.setCustomerPhone(request.customerPhone());
        reservation.setReservationTime(request.reservationTime());
        reservation.setStatus(ReservationStatus.PENDING);
        return repository.save(reservation);
    }

    @Transactional
    public Reservation update(Long id, ReservationRequest request) {
        restaurantClient.getTable(request.tableId());
        Reservation reservation = getById(id);
        reservation.setTableId(request.tableId());
        reservation.setCustomerName(request.customerName());
        reservation.setCustomerPhone(request.customerPhone());
        reservation.setReservationTime(request.reservationTime());
        if (request.status() != null) {
            reservation.setStatus(request.status());
        }
        return repository.save(reservation);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getById(id));
    }

    @Transactional
    public Reservation confirm(Long id) {
        Reservation reservation = getById(id);
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new ReservationConflictException("Only pending reservations can be confirmed");
        }
        reservation.setStatus(ReservationStatus.CONFIRMED);
        Reservation confirmed = repository.save(reservation);
        RestaurantClient.TableView table = restaurantClient.getTable(reservation.getTableId());
        eventPublisher.publish(
                "RESERVATION_CONFIRMED",
                confirmed.getId(),
                java.util.Map.of(
                        "reservationId", confirmed.getId(),
                        "customerName", confirmed.getCustomerName(),
                        "tableNumber", table.number(),
                        "reservationTime", confirmed.getReservationTime().toString()
                )
        );
        return confirmed;
    }

    @Transactional
    public Reservation cancel(Long id) {
        Reservation reservation = getById(id);
        if (reservation.getStatus() != ReservationStatus.PENDING
                && reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new ReservationConflictException("Reservation cannot be cancelled");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        return repository.save(reservation);
    }

    @Transactional
    public void complete(Long id) {
        Reservation reservation = getById(id);
        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new ReservationConflictException("Only confirmed reservations can be completed");
        }
        reservation.setStatus(ReservationStatus.COMPLETED);
        repository.save(reservation);
    }
}
