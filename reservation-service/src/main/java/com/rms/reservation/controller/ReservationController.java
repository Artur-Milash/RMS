package com.rms.reservation.controller;

import com.rms.reservation.annotation.ReservationMutationAudit;
import com.rms.reservation.dto.ReservationRequest;
import com.rms.reservation.dto.ReservationResponse;
import com.rms.reservation.mapper.ReservationMapper;
import com.rms.reservation.service.ReservationService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@PreAuthorize("hasAnyRole('MANAGER', 'WAITER')")
public class ReservationController {
    private final ReservationService reservationService;
    private final ReservationMapper reservationMapper;

    public ReservationController(ReservationService reservationService, ReservationMapper reservationMapper) {
        this.reservationService = reservationService;
        this.reservationMapper = reservationMapper;
    }

    @GetMapping
    public List<ReservationResponse> getAll() {
        return reservationService.getAll().stream().map(reservationMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    public ReservationResponse getById(@PathVariable Long id) {
        return reservationMapper.toResponse(reservationService.getById(id));
    }

    @GetMapping("/table/{tableId}")
    public List<ReservationResponse> getByTable(@PathVariable Long tableId) {
        return reservationService.getByTable(tableId).stream().map(reservationMapper::toResponse).toList();
    }

    @PostMapping
    public ResponseEntity<ReservationResponse> create(@Valid @RequestBody ReservationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reservationMapper.toResponse(reservationService.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public ReservationResponse update(
            @PathVariable Long id,
            @Valid @RequestBody ReservationRequest request
    ) {
        return reservationMapper.toResponse(reservationService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        reservationService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/confirm")
    @ReservationMutationAudit
    public ResponseEntity<Void> confirm(@PathVariable Long id) {
        reservationService.confirm(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cancel")
    @ReservationMutationAudit
    public ResponseEntity<Void> cancel(@PathVariable Long id) {
        reservationService.cancel(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/complete")
    @ReservationMutationAudit
    public ResponseEntity<Void> complete(@PathVariable Long id) {
        reservationService.complete(id);
        return ResponseEntity.noContent().build();
    }
}
