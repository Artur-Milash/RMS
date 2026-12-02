package com.rms.restaurant_management_system.order.service;

import com.rms.restaurant_management_system.common.exception.BusinessConflictException;
import com.rms.restaurant_management_system.common.exception.ForbiddenOperationException;
import com.rms.restaurant_management_system.common.exception.InsufficientStockException;
import com.rms.restaurant_management_system.common.exception.InvalidStateException;
import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.order.model.Order;
import com.rms.restaurant_management_system.order.model.OrderStatus;
import com.rms.restaurant_management_system.order.order_item.dto.OrderItemCreateRequest;
import com.rms.restaurant_management_system.order.order_item.service.OrderItemService;
import com.rms.restaurant_management_system.order.repo.OrderRepository;
import com.rms.restaurant_management_system.integration.outbox.OutboxEventService;
import com.rms.restaurant_management_system.restaurant_table.model.RestaurantTable;
import com.rms.restaurant_management_system.restaurant_table.repo.TableRepository;
import com.rms.restaurant_management_system.sideeffect.event.KitchenOrderNotificationRequested;
import com.rms.restaurant_management_system.user.model.User;
import com.rms.restaurant_management_system.user.model.UserRole;
import com.rms.restaurant_management_system.user.repo.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private TableRepository tableRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrderItemService orderItemService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private OutboxEventService outboxEventService;

    @InjectMocks
    private OrderService orderService;

    private static Order order(Long id, OrderStatus status) {
        return Order.builder().id(id).status(status).build();
    }

    private static User user(Long id, UserRole role, boolean active) {
        return User.builder().id(id).role(role).active(active).build();
    }

    private static RestaurantTable table(Long id) {
        return RestaurantTable.builder().id(id).number(1).seatsCount(4).build();
    }

    @Test
    void getAll_ordersExist_returnsRequestedPage() {
        List<Order> orders = List.of(order(1L, OrderStatus.OPEN), order(2L, OrderStatus.CLOSED));
        Pageable pageable = PageRequest.of(0, 20);
        Page<Order> expectedPage = new PageImpl<>(orders, pageable, orders.size());
        when(orderRepository.findAll(pageable)).thenReturn(expectedPage);

        Page<Order> result = orderService.getAll(pageable);

        assertEquals(orders, result.getContent());
        assertEquals(2, result.getTotalElements());
    }

    @Test
    void getAll_noOrders_returnsEmptyPage() {
        Pageable pageable = PageRequest.of(0, 20);
        when(orderRepository.findAll(pageable)).thenReturn(Page.empty(pageable));

        Page<Order> result = orderService.getAll(pageable);

        assertTrue(result.isEmpty());
    }

    @Test
    void createOrder_validTableAndActiveWaiter_savesOpenOrder() {
        RestaurantTable table = table(1L);
        User waiter = user(2L, UserRole.WAITER, true);
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table));
        when(userRepository.findById(2L)).thenReturn(Optional.of(waiter));
        when(orderRepository.findByTableIdAndStatus(1L, OrderStatus.OPEN)).thenReturn(List.of());
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order result = orderService.createOrder(1L, 2L);

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        assertSame(table, captor.getValue().getTable());
        assertSame(waiter, captor.getValue().getWaiter());
        assertEquals(OrderStatus.OPEN, captor.getValue().getStatus());
        assertNotNull(captor.getValue().getCreatedAt());
        assertSame(captor.getValue(), result);
        verify(outboxEventService).enqueue(eq("ORDER_CREATED"), eq("order.created"), nullable(Long.class), any());
    }

    @Test
    void createOrder_tableNotFound_throwsResourceNotFoundException() {
        when(tableRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> orderService.createOrder(1L, 2L));

        assertEquals("Table not found", exception.getMessage());
        verify(orderRepository, never()).save(any());
        verify(outboxEventService, never()).enqueue(any(), any(), any(), any());
    }

    @Test
    void createOrder_waiterNotFound_throwsResourceNotFoundException() {
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table(1L)));
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> orderService.createOrder(1L, 2L));

        assertEquals("Waiter not found", exception.getMessage());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrder_inactiveWaiter_throwsForbiddenOperationException() {
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table(1L)));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(2L, UserRole.WAITER, false)));

        ForbiddenOperationException exception =
                assertThrows(ForbiddenOperationException.class, () -> orderService.createOrder(1L, 2L));

        assertEquals("User is not active", exception.getMessage());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrder_userIsNotWaiter_throwsForbiddenOperationException() {
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table(1L)));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(2L, UserRole.CHEF, true)));

        ForbiddenOperationException exception =
                assertThrows(ForbiddenOperationException.class, () -> orderService.createOrder(1L, 2L));

        assertEquals("User is not a waiter", exception.getMessage());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrder_tableHasOpenOrder_throwsBusinessConflictException() {
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table(1L)));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(2L, UserRole.WAITER, true)));
        when(orderRepository.findByTableIdAndStatus(1L, OrderStatus.OPEN))
                .thenReturn(List.of(order(9L, OrderStatus.OPEN)));

        BusinessConflictException exception =
                assertThrows(BusinessConflictException.class, () -> orderService.createOrder(1L, 2L));

        assertEquals("Table already has an open order", exception.getMessage());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrderWithItems_twoItems_addsEachItemToCreatedOrder() {
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table(1L)));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(2L, UserRole.WAITER, true)));
        when(orderRepository.findByTableIdAndStatus(1L, OrderStatus.OPEN)).thenReturn(List.of());
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order saved = invocation.getArgument(0);
            saved.setId(7L);
            return saved;
        });
        List<OrderItemCreateRequest> items = List.of(
                new OrderItemCreateRequest(10L, 2),
                new OrderItemCreateRequest(11L, 5));

        Order result = orderService.createOrder(1L, 2L, items);

        assertEquals(7L, result.getId());
        verify(orderItemService).addItem(7L, 10L, 2);
        verify(orderItemService).addItem(7L, 11L, 5);
        verify(eventPublisher).publishEvent(any(KitchenOrderNotificationRequested.class));
    }

    @Test
    void createOrderWithItems_emptyItemList_doesNotAddAnyItem() {
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table(1L)));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(2L, UserRole.WAITER, true)));
        when(orderRepository.findByTableIdAndStatus(1L, OrderStatus.OPEN)).thenReturn(List.of());
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order result = orderService.createOrder(1L, 2L, List.of());

        assertEquals(OrderStatus.OPEN, result.getStatus());
        verify(orderRepository).save(result);
        verify(orderItemService, never()).addItem(anyLong(), anyLong(), anyInt());
    }

    @Test
    void createOrderWithItems_tableNotFound_throwsAndAddsNoItems() {
        when(tableRepository.findById(1L)).thenReturn(Optional.empty());
        List<OrderItemCreateRequest> items = List.of(new OrderItemCreateRequest(10L, 2));

        assertThrows(ResourceNotFoundException.class, () -> orderService.createOrder(1L, 2L, items));

        verify(orderItemService, never()).addItem(anyLong(), anyLong(), anyInt());
    }

    @Test
    void createOrderWithItems_itemServiceFails_propagatesException() {
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table(1L)));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(2L, UserRole.WAITER, true)));
        when(orderRepository.findByTableIdAndStatus(1L, OrderStatus.OPEN)).thenReturn(List.of());
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order saved = invocation.getArgument(0);
            saved.setId(7L);
            return saved;
        });
        when(orderItemService.addItem(7L, 10L, 2)).thenThrow(new InsufficientStockException("Not enough product: Flour"));
        List<OrderItemCreateRequest> items = List.of(new OrderItemCreateRequest(10L, 2));

        InsufficientStockException exception =
                assertThrows(InsufficientStockException.class, () -> orderService.createOrder(1L, 2L, items));

        assertEquals("Not enough product: Flour", exception.getMessage());
        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        assertEquals(7L, captor.getValue().getId());
        assertEquals(1L, captor.getValue().getTable().getId());
        assertEquals(2L, captor.getValue().getWaiter().getId());
        assertEquals(OrderStatus.OPEN, captor.getValue().getStatus());
        verify(orderItemService).addItem(7L, 10L, 2);
    }

    @Test
    void getOrder_orderExists_returnsOrder() {
        Order order = order(1L, OrderStatus.OPEN);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        Order result = orderService.getOrder(1L);

        assertSame(order, result);
    }

    @Test
    void getOrder_orderMissing_throwsResourceNotFoundException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> orderService.getOrder(1L));

        assertEquals("Order not found", exception.getMessage());
    }

    @Test
    void getOpenOrders_openOrdersExist_returnsOnlyRepositoryOpenOrders() {
        List<Order> orders = List.of(order(1L, OrderStatus.OPEN));
        when(orderRepository.findByStatus(OrderStatus.OPEN)).thenReturn(orders);

        List<Order> result = orderService.getOpenOrders();

        assertEquals(orders, result);
        verify(orderRepository, times(1)).findByStatus(OrderStatus.OPEN);
    }

    @Test
    void getOpenOrders_noOpenOrders_returnsEmptyList() {
        when(orderRepository.findByStatus(OrderStatus.OPEN)).thenReturn(List.of());

        List<Order> result = orderService.getOpenOrders();

        assertTrue(result.isEmpty());
    }

    @Test
    void getWaiterOrders_waiterHasOrders_returnsOrders() {
        List<Order> orders = List.of(order(1L, OrderStatus.OPEN), order(2L, OrderStatus.CLOSED));
        when(orderRepository.findByWaiterId(5L)).thenReturn(orders);

        List<Order> result = orderService.getWaiterOrders(5L);

        assertEquals(orders, result);
    }

    @Test
    void getWaiterOrders_waiterHasNoOrders_returnsEmptyList() {
        when(orderRepository.findByWaiterId(5L)).thenReturn(List.of());

        List<Order> result = orderService.getWaiterOrders(5L);

        assertTrue(result.isEmpty());
    }

    @Test
    void closeOrder_openOrder_setsStatusClosed() {
        Order order = order(1L, OrderStatus.OPEN);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        orderService.closeOrder(1L);

        assertEquals(OrderStatus.CLOSED, order.getStatus());
    }

    @Test
    void closeOrder_orderMissing_throwsResourceNotFoundException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderService.closeOrder(1L));
    }

    @Test
    void closeOrder_alreadyClosedOrder_throwsInvalidStateException() {
        Order order = order(1L, OrderStatus.CLOSED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        InvalidStateException exception =
                assertThrows(InvalidStateException.class, () -> orderService.closeOrder(1L));

        assertEquals("Order is not open", exception.getMessage());
        assertEquals(OrderStatus.CLOSED, order.getStatus());
    }

    @Test
    void cancelOrder_openOrder_setsStatusCancelled() {
        Order order = order(1L, OrderStatus.OPEN);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        orderService.cancelOrder(1L);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void cancelOrder_orderMissing_throwsResourceNotFoundException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderService.cancelOrder(1L));
    }

    @Test
    void cancelOrder_closedOrder_throwsInvalidStateException() {
        Order order = order(1L, OrderStatus.CLOSED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        InvalidStateException exception =
                assertThrows(InvalidStateException.class, () -> orderService.cancelOrder(1L));

        assertEquals("Order cannot be cancelled", exception.getMessage());
        assertEquals(OrderStatus.CLOSED, order.getStatus());
    }
}
