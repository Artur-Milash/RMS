package com.rms.restaurant_management_system.reservation.service;

import com.rms.restaurant_management_system.common.exception.BusinessConflictException;
import com.rms.restaurant_management_system.common.exception.InvalidStateException;
import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.reservation.dto.ReservationUpdateRequest;
import com.rms.restaurant_management_system.reservation.model.Reservation;
import com.rms.restaurant_management_system.reservation.model.ReservationStatus;
import com.rms.restaurant_management_system.reservation.repo.ReservationRepository;
import com.rms.restaurant_management_system.integration.outbox.OutboxEventService;
import com.rms.restaurant_management_system.restaurant_table.model.RestaurantTable;
import com.rms.restaurant_management_system.restaurant_table.repo.TableRepository;
import com.rms.restaurant_management_system.sideeffect.event.ReservationConfirmationRequested;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    private static final LocalDateTime TIME = LocalDateTime.of(2030, 5, 20, 19, 0);

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private TableRepository tableRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private OutboxEventService outboxEventService;

    @InjectMocks
    private ReservationService reservationService;

    private static RestaurantTable table(Long id) {
        return RestaurantTable.builder().id(id).number(1).seatsCount(4).build();
    }

    private static Reservation reservation(Long id, ReservationStatus status) {
        return Reservation.builder().id(id).status(status).table(table(1L))
                .customerName("Ann").customerPhone("123").reservationTime(TIME).build();
    }

    @Test
    void getAll_reservationsExist_returnsAll() {
        List<Reservation> reservations = List.of(reservation(1L, ReservationStatus.PENDING));
        when(reservationRepository.findAll()).thenReturn(reservations);

        List<Reservation> result = reservationService.getAll();

        assertEquals(reservations, result);
    }

    @Test
    void getAll_noReservations_returnsEmptyList() {
        when(reservationRepository.findAll()).thenReturn(List.of());

        List<Reservation> result = reservationService.getAll();

        assertTrue(result.isEmpty());
    }

    @Test
    void createReservation_noConflicts_savesPendingReservation() {
        RestaurantTable table = table(1L);
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table));
        when(reservationRepository.findByTableIdAndReservationTimeBetween(1L, TIME.minusHours(2), TIME.plusHours(2)))
                .thenReturn(List.of());
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation result = reservationService.createReservation(1L, "Ann", "123", TIME);

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationRepository).save(captor.capture());
        assertSame(table, captor.getValue().getTable());
        assertEquals("Ann", captor.getValue().getCustomerName());
        assertEquals("123", captor.getValue().getCustomerPhone());
        assertEquals(TIME, captor.getValue().getReservationTime());
        assertEquals(ReservationStatus.PENDING, captor.getValue().getStatus());
        assertSame(captor.getValue(), result);
        verify(eventPublisher, never()).publishEvent(any(ReservationConfirmationRequested.class));
    }

    @Test
    void createReservation_nonPendingReservationInWindow_stillAllowsBooking() {
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table(1L)));
        when(reservationRepository.findByTableIdAndReservationTimeBetween(1L, TIME.minusHours(2), TIME.plusHours(2)))
                .thenReturn(List.of(
                        reservation(8L, ReservationStatus.CANCELLED),
                        reservation(9L, ReservationStatus.COMPLETED)));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation result = reservationService.createReservation(1L, "Ann", "123", TIME);

        assertEquals(ReservationStatus.PENDING, result.getStatus());
    }

    @Test
    void createReservation_pendingReservationInWindow_throwsBusinessConflictException() {
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table(1L)));
        when(reservationRepository.findByTableIdAndReservationTimeBetween(1L, TIME.minusHours(2), TIME.plusHours(2)))
                .thenReturn(List.of(reservation(8L, ReservationStatus.PENDING)));

        BusinessConflictException exception = assertThrows(BusinessConflictException.class,
                () -> reservationService.createReservation(1L, "Ann", "123", TIME));

        assertEquals("Table is already reserved", exception.getMessage());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void createReservation_confirmedReservationInWindow_throwsBusinessConflictException() {
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table(1L)));
        when(reservationRepository.findByTableIdAndReservationTimeBetween(1L, TIME.minusHours(2), TIME.plusHours(2)))
                .thenReturn(List.of(reservation(8L, ReservationStatus.CONFIRMED)));

        BusinessConflictException exception = assertThrows(BusinessConflictException.class,
                () -> reservationService.createReservation(1L, "Ann", "123", TIME));

        assertEquals("Table is already reserved", exception.getMessage());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void createReservation_tableMissing_throwsResourceNotFoundException() {
        when(tableRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> reservationService.createReservation(1L, "Ann", "123", TIME));

        assertEquals("Table not found", exception.getMessage());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void getReservation_exists_returnsReservation() {
        Reservation reservation = reservation(1L, ReservationStatus.PENDING);
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(reservation));

        Reservation result = reservationService.getReservation(1L);

        assertSame(reservation, result);
    }

    @Test
    void getReservation_missing_throwsResourceNotFoundException() {
        when(reservationRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> reservationService.getReservation(1L));

        assertEquals("Reservation not found", exception.getMessage());
    }

    @Test
    void getTableReservations_tableHasReservations_returnsThem() {
        List<Reservation> reservations = List.of(reservation(1L, ReservationStatus.PENDING));
        when(reservationRepository.findByTableId(1L)).thenReturn(reservations);

        List<Reservation> result = reservationService.getTableReservations(1L);

        assertEquals(reservations, result);
    }

    @Test
    void getTableReservations_tableHasNoReservations_returnsEmptyList() {
        when(reservationRepository.findByTableId(1L)).thenReturn(List.of());

        List<Reservation> result = reservationService.getTableReservations(1L);

        assertTrue(result.isEmpty());
    }

    @Test
    void update_validRequest_appliesAllFieldsAndSaves() {
        Reservation existing = reservation(1L, ReservationStatus.PENDING);
        RestaurantTable newTable = table(2L);
        LocalDateTime newTime = TIME.plusDays(1);
        ReservationUpdateRequest request =
                new ReservationUpdateRequest(2L, "Bob", "456", newTime, ReservationStatus.COMPLETED);
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(tableRepository.findById(2L)).thenReturn(Optional.of(newTable));
        when(reservationRepository.save(existing)).thenReturn(existing);

        Reservation result = reservationService.update(1L, request);

        assertSame(newTable, result.getTable());
        assertEquals("Bob", result.getCustomerName());
        assertEquals("456", result.getCustomerPhone());
        assertEquals(newTime, result.getReservationTime());
        assertEquals(ReservationStatus.COMPLETED, result.getStatus());
        verify(reservationRepository).save(existing);
    }

    @Test
    void update_reservationMissing_throwsResourceNotFoundException() {
        ReservationUpdateRequest request =
                new ReservationUpdateRequest(2L, "Bob", "456", TIME, ReservationStatus.PENDING);
        when(reservationRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> reservationService.update(1L, request));

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void update_tableMissing_throwsResourceNotFoundExceptionAndKeepsReservation() {
        Reservation existing = reservation(1L, ReservationStatus.PENDING);
        ReservationUpdateRequest request =
                new ReservationUpdateRequest(2L, "Bob", "456", TIME, ReservationStatus.PENDING);
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(tableRepository.findById(2L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> reservationService.update(1L, request));

        assertEquals("Table not found", exception.getMessage());
        assertEquals("Ann", existing.getCustomerName());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void delete_reservationExists_deletesIt() {
        Reservation existing = reservation(1L, ReservationStatus.PENDING);
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(existing));

        reservationService.delete(1L);

        verify(reservationRepository).delete(existing);
    }

    @Test
    void delete_reservationMissing_throwsAndDeletesNothing() {
        when(reservationRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> reservationService.delete(1L));

        verify(reservationRepository, never()).delete(any());
    }

    @Test
    void cancelReservation_pendingReservation_setsStatusCancelled() {
        Reservation existing = reservation(1L, ReservationStatus.PENDING);
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(existing));

        reservationService.cancelReservation(1L);

        assertEquals(ReservationStatus.CANCELLED, existing.getStatus());
    }

    @Test
    void cancelReservation_completedReservation_throwsInvalidStateException() {
        Reservation existing = reservation(1L, ReservationStatus.COMPLETED);
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(existing));

        InvalidStateException exception =
                assertThrows(InvalidStateException.class, () -> reservationService.cancelReservation(1L));

        assertEquals("Reservation cannot be cancelled", exception.getMessage());
        assertEquals(ReservationStatus.COMPLETED, existing.getStatus());
    }

    @Test
    void cancelReservation_missing_throwsResourceNotFoundException() {
        when(reservationRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> reservationService.cancelReservation(1L));
    }

    @Test
    void confirmReservation_pendingReservation_setsConfirmedAndPublishesConfirmation() {
        Reservation existing = reservation(1L, ReservationStatus.PENDING);
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(existing));

        reservationService.confirmReservation(1L);

        assertEquals(ReservationStatus.CONFIRMED, existing.getStatus());
        verify(eventPublisher).publishEvent(any(ReservationConfirmationRequested.class));
        verify(outboxEventService).enqueue(
                eq("RESERVATION_CONFIRMED"),
                eq("reservation.confirmed"),
                eq(1L),
                any()
        );
    }

    @Test
    void confirmReservation_alreadyConfirmed_throwsInvalidStateException() {
        Reservation existing = reservation(1L, ReservationStatus.CONFIRMED);
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(existing));

        InvalidStateException exception =
                assertThrows(InvalidStateException.class, () -> reservationService.confirmReservation(1L));

        assertEquals("Reservation cannot be confirmed", exception.getMessage());
        verify(eventPublisher, never()).publishEvent(any(ReservationConfirmationRequested.class));
        verify(outboxEventService, never()).enqueue(anyString(), anyString(), anyLong(), any());
    }

    @Test
    void completeReservation_confirmedReservation_setsStatusCompleted() {
        Reservation existing = reservation(1L, ReservationStatus.CONFIRMED);
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(existing));

        reservationService.completeReservation(1L);

        assertEquals(ReservationStatus.COMPLETED, existing.getStatus());
    }

    @Test
    void completeReservation_pendingReservation_throwsInvalidStateException() {
        Reservation existing = reservation(1L, ReservationStatus.PENDING);
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(existing));

        InvalidStateException exception =
                assertThrows(InvalidStateException.class, () -> reservationService.completeReservation(1L));

        assertEquals("Only confirmed reservations can be completed", exception.getMessage());
    }

    @Test
    void completeReservation_cancelledReservation_throwsInvalidStateException() {
        Reservation existing = reservation(1L, ReservationStatus.CANCELLED);
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(existing));

        InvalidStateException exception =
                assertThrows(InvalidStateException.class, () -> reservationService.completeReservation(1L));

        assertEquals("Only confirmed reservations can be completed", exception.getMessage());
        assertEquals(ReservationStatus.CANCELLED, existing.getStatus());
    }

    @Test
    void completeReservation_missing_throwsResourceNotFoundException() {
        when(reservationRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> reservationService.completeReservation(1L));
    }
}
