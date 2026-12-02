package com.rms.restaurant_management_system.bill.service;

import com.rms.restaurant_management_system.bill.model.Bill;
import com.rms.restaurant_management_system.bill.model.BillStatus;
import com.rms.restaurant_management_system.bill.model.PaymentMethod;
import com.rms.restaurant_management_system.bill.repo.BillRepository;
import com.rms.restaurant_management_system.integration.outbox.OutboxEventService;
import com.rms.restaurant_management_system.common.exception.BusinessConflictException;
import com.rms.restaurant_management_system.common.exception.InvalidStateException;
import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.order.model.Order;
import com.rms.restaurant_management_system.order.model.OrderStatus;
import com.rms.restaurant_management_system.order.order_item.model.OrderItem;
import com.rms.restaurant_management_system.order.order_item.repo.OrderItemRepository;
import com.rms.restaurant_management_system.order.repo.OrderRepository;
import com.rms.restaurant_management_system.sideeffect.event.ReceiptPdfRequested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
class BillServiceTest {

    @Mock
    private BillRepository billRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private OutboxEventService outboxEventService;

    @InjectMocks
    private BillService billService;

    private static Order order(Long id, OrderStatus status) {
        return Order.builder().id(id).status(status).build();
    }

    private static OrderItem item(String price, int quantity) {
        return OrderItem.builder().priceAtOrder(new BigDecimal(price)).quantity(quantity).build();
    }

    private static Bill bill(Long id, BillStatus status, Order order) {
        return Bill.builder().id(id).status(status).order(order).totalAmount(BigDecimal.TEN).build();
    }

    @Test
    void getAll_billsExist_returnsAllBills() {
        List<Bill> bills = List.of(bill(1L, BillStatus.PENDING, null), bill(2L, BillStatus.PAID, null));
        when(billRepository.findAll()).thenReturn(bills);

        List<Bill> result = billService.getAll();

        assertEquals(bills, result);
    }

    @Test
    void getAll_noBills_returnsEmptyList() {
        when(billRepository.findAll()).thenReturn(List.of());

        List<Bill> result = billService.getAll();

        assertTrue(result.isEmpty());
    }

    @Test
    void createBill_openOrderWithItems_savesPendingBillWithSummedTotal() {
        Order order = order(1L, OrderStatus.OPEN);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(1L)).thenReturn(List.of(item("10.50", 2), item("5.00", 1)));
        when(billRepository.save(any(Bill.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Bill result = billService.createBill(1L);

        ArgumentCaptor<Bill> captor = ArgumentCaptor.forClass(Bill.class);
        verify(billRepository).save(captor.capture());
        assertSame(order, captor.getValue().getOrder());
        assertEquals(BillStatus.PENDING, captor.getValue().getStatus());
        assertEquals(0, new BigDecimal("26.00").compareTo(result.getTotalAmount()));
    }

    @Test
    void createBill_orderWithoutItems_savesBillWithZeroTotal() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order(1L, OrderStatus.OPEN)));
        when(orderItemRepository.findByOrderId(1L)).thenReturn(List.of());
        when(billRepository.save(any(Bill.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Bill result = billService.createBill(1L);

        assertEquals(0, BigDecimal.ZERO.compareTo(result.getTotalAmount()));
        ArgumentCaptor<Bill> captor = ArgumentCaptor.forClass(Bill.class);
        verify(billRepository).save(captor.capture());
        assertEquals(0, BigDecimal.ZERO.compareTo(captor.getValue().getTotalAmount()));
    }

    @Test
    void createBill_orderNotFound_throwsResourceNotFoundException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> billService.createBill(1L));

        assertEquals("Order not found", exception.getMessage());
        verify(billRepository, never()).save(any());
    }

    @Test
    void createBill_orderNotOpen_throwsInvalidStateException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order(1L, OrderStatus.CLOSED)));

        InvalidStateException exception =
                assertThrows(InvalidStateException.class, () -> billService.createBill(1L));

        assertEquals("Order is not open", exception.getMessage());
        verify(billRepository, never()).save(any());
    }

    @Test
    void createBill_billAlreadyExists_throwsBusinessConflictException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order(1L, OrderStatus.OPEN)));
        when(billRepository.existsByOrderId(1L)).thenReturn(true);

        BusinessConflictException exception =
                assertThrows(BusinessConflictException.class, () -> billService.createBill(1L));

        assertEquals("Bill already exists", exception.getMessage());
        verify(billRepository, never()).save(any());
    }

    @Test
    void createAndPayBill_validOrder_returnsPaidBillAndClosesOrder() {
        Order order = order(1L, OrderStatus.OPEN);
        AtomicReference<Bill> savedBill = new AtomicReference<>();
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(1L)).thenReturn(List.of(item("20.00", 1)));
        when(billRepository.save(any(Bill.class))).thenAnswer(invocation -> {
            Bill bill = invocation.getArgument(0);
            bill.setId(5L);
            savedBill.set(bill);
            return bill;
        });
        when(billRepository.findById(5L)).thenAnswer(invocation -> Optional.of(savedBill.get()));

        Bill result = billService.createAndPayBill(1L, PaymentMethod.CARD);

        assertEquals(BillStatus.PAID, result.getStatus());
        assertEquals(PaymentMethod.CARD, result.getPaymentMethod());
        assertEquals(OrderStatus.CLOSED, order.getStatus());
        assertNotNull(result.getPaymentTime());
        ArgumentCaptor<Bill> captor = ArgumentCaptor.forClass(Bill.class);
        verify(billRepository).save(captor.capture());
        assertSame(order, captor.getValue().getOrder());
        assertEquals(BillStatus.PAID, captor.getValue().getStatus());
        assertEquals(0, new BigDecimal("20.00").compareTo(captor.getValue().getTotalAmount()));
        verify(eventPublisher).publishEvent(any(ReceiptPdfRequested.class));
    }

    @Test
    void createAndPayBill_orderNotFound_throwsAndDoesNotPay() {
        when(orderRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> billService.createAndPayBill(1L, PaymentMethod.CASH));

        verify(billRepository, never()).findById(any());
        verify(billRepository, never()).save(any());
    }

    @Test
    void payBill_pendingBill_marksPaidWithMethodAndClosesOrder() {
        Order order = order(1L, OrderStatus.OPEN);
        Bill bill = bill(3L, BillStatus.PENDING, order);
        when(billRepository.findById(3L)).thenReturn(Optional.of(bill));

        Bill result = billService.payBill(3L, PaymentMethod.CASH);

        assertEquals(BillStatus.PAID, result.getStatus());
        assertEquals(PaymentMethod.CASH, result.getPaymentMethod());
        assertNotNull(result.getPaymentTime());
        assertEquals(OrderStatus.CLOSED, order.getStatus());
        verify(eventPublisher).publishEvent(any(ReceiptPdfRequested.class));
        verify(outboxEventService).enqueue(eq("BILL_PAID"), eq("bill.paid"), eq(3L), any());
    }

    @Test
    void payBill_billNotFound_throwsResourceNotFoundException() {
        when(billRepository.findById(3L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> billService.payBill(3L, PaymentMethod.CASH));

        assertEquals("Bill not found", exception.getMessage());
    }

    @Test
    void payBill_billAlreadyPaid_throwsInvalidStateExceptionAndKeepsOrderOpen() {
        Order order = order(1L, OrderStatus.OPEN);
        Bill bill = bill(3L, BillStatus.PAID, order);
        when(billRepository.findById(3L)).thenReturn(Optional.of(bill));

        InvalidStateException exception =
                assertThrows(InvalidStateException.class, () -> billService.payBill(3L, PaymentMethod.CARD));

        assertEquals("Bill is already paid", exception.getMessage());
        assertEquals(OrderStatus.OPEN, order.getStatus());
        verify(outboxEventService, never()).enqueue(anyString(), anyString(), anyLong(), any());
    }

    @Test
    void getBillByOrder_billExists_returnsBill() {
        Bill bill = bill(3L, BillStatus.PENDING, null);
        when(billRepository.findByOrderId(1L)).thenReturn(Optional.of(bill));

        Bill result = billService.getBillByOrder(1L);

        assertSame(bill, result);
    }

    @Test
    void getBillByOrder_billMissing_throwsResourceNotFoundException() {
        when(billRepository.findByOrderId(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> billService.getBillByOrder(1L));

        assertEquals("Bill not found", exception.getMessage());
    }
}
