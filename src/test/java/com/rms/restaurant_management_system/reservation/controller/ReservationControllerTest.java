package com.rms.restaurant_management_system.reservation.controller;

import com.rms.restaurant_management_system.reservation.dto.ReservationCreateRequest;
import com.rms.restaurant_management_system.reservation.dto.ReservationUpdateRequest;
import com.rms.restaurant_management_system.reservation.mapper.ReservationMapper;
import com.rms.restaurant_management_system.reservation.model.ReservationStatus;
import com.rms.restaurant_management_system.reservation.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationControllerTest {

    private static final LocalDateTime RESERVATION_TIME = LocalDateTime.parse("2100-01-01T18:00:00");

    @Mock
    private ReservationService reservationService;

    @Mock
    private ReservationMapper reservationMapper;

    @InjectMocks
    private ReservationController reservationController;

    @Test
    void getAll_delegatesToServiceAndMapper() {
        when(reservationService.getAll()).thenReturn(List.of());

        reservationController.getAll();

        verify(reservationService).getAll();
        verify(reservationMapper).toResponseList(List.of());
    }

    @Test
    void getById_delegatesIdToService() {
        reservationController.getById(4L);

        verify(reservationService).getReservation(4L);
        verify(reservationMapper).toResponse(null);
    }

    @Test
    void getByTable_delegatesTableId() {
        when(reservationService.getTableReservations(9L)).thenReturn(List.of());

        reservationController.getByTable(9L);

        verify(reservationService).getTableReservations(9L);
        verify(reservationMapper).toResponseList(List.of());
    }

    @Test
    void create_returnsCreatedAndDelegatesRequestFields() {
        ReservationCreateRequest request =
                new ReservationCreateRequest(9L, "Alice", "555-0100", RESERVATION_TIME);

        var response = reservationController.create(request);

        assertEquals(201, response.getStatusCode().value());
        verify(reservationService).createReservation(9L, "Alice", "555-0100", RESERVATION_TIME);
        verify(reservationMapper).toResponse(null);
    }

    @Test
    void update_delegatesIdAndRequest() {
        ReservationUpdateRequest request =
                new ReservationUpdateRequest(9L, "Alice", "555-0100", RESERVATION_TIME, ReservationStatus.PENDING);

        reservationController.update(4L, request);

        verify(reservationService).update(4L, request);
        verify(reservationMapper).toResponse(null);
    }

    @Test
    void complete_returnsNoContentAndDelegatesId() {
        var response = reservationController.complete(4L);

        assertEquals(204, response.getStatusCode().value());
        verify(reservationService).completeReservation(4L);
    }

    @Test
    void confirm_returnsNoContentAndDelegatesId() {
        var response = reservationController.confirm(4L);

        assertEquals(204, response.getStatusCode().value());
        verify(reservationService).confirmReservation(4L);
    }

    @Test
    void cancel_returnsNoContentAndDelegatesId() {
        var response = reservationController.cancel(4L);

        assertEquals(204, response.getStatusCode().value());
        verify(reservationService).cancelReservation(4L);
    }

    @Test
    void delete_returnsNoContentAndDelegatesId() {
        var response = reservationController.delete(4L);

        assertEquals(204, response.getStatusCode().value());
        verify(reservationService).delete(4L);
    }
}
