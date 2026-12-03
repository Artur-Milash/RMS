package com.rms.order.service;

import com.rms.order.messaging.BusinessEventPublisher;
import com.rms.order.model.Bill;
import com.rms.order.model.BillStatus;
import com.rms.order.model.OrderEntity;
import com.rms.order.model.OrderItem;
import com.rms.order.model.OrderStatus;
import com.rms.order.model.PaymentMethod;
import com.rms.order.repo.BillRepository;
import com.rms.order.repo.OrderItemRepository;
import com.rms.order.repo.OrderRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BillServiceTest {
    @Test
    void createAndPayCalculatesTotalClosesOrderAndPublishesEvent() {
        BillRepository billRepository = mock(BillRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        OrderItemRepository orderItemRepository = mock(OrderItemRepository.class);
        BusinessEventPublisher eventPublisher = mock(BusinessEventPublisher.class);
        OrderEntity order = new OrderEntity();
        order.setId(42L);
        order.setStatus(OrderStatus.OPEN);
        OrderItem item = new OrderItem();
        item.setQuantity(2);
        item.setPriceAtOrder(new BigDecimal("12.50"));

        when(orderRepository.findById(42L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(42L)).thenReturn(List.of(item));
        when(billRepository.save(any(Bill.class))).thenAnswer(invocation -> {
            Bill bill = invocation.getArgument(0);
            if (bill.getId() == null) {
                bill.setId(9L);
            }
            return bill;
        });

        Bill paid = new BillService(
                billRepository,
                orderRepository,
                orderItemRepository,
                eventPublisher
        ).createAndPay(42L, PaymentMethod.CARD);

        assertEquals(new BigDecimal("25.00"), paid.getTotalAmount());
        assertEquals(BillStatus.PAID, paid.getStatus());
        assertEquals(PaymentMethod.CARD, paid.getPaymentMethod());
        assertEquals(OrderStatus.CLOSED, order.getStatus());
        verify(eventPublisher).publish(org.mockito.ArgumentMatchers.eq("BILL_PAID"), org.mockito.ArgumentMatchers.eq(9L), any());
    }
}
