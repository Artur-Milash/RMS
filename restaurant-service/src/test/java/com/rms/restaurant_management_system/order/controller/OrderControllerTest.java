package com.rms.restaurant_management_system.order.controller;

import com.rms.restaurant_management_system.auth.service.CurrentUserService;
import com.rms.restaurant_management_system.order.dto.OrderCreateRequest;
import com.rms.restaurant_management_system.order.mapper.OrderMapper;
import com.rms.restaurant_management_system.order.model.Order;
import com.rms.restaurant_management_system.order.order_item.dto.OrderItemCreateRequest;
import com.rms.restaurant_management_system.order.order_item.service.OrderItemService;
import com.rms.restaurant_management_system.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock
    private OrderService orderService;

    @Mock
    private OrderItemService orderItemService;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private OrderController orderController;

    @Test
    void getAll_returnsOnePageAndMapsEachOrderWithItsItems() {
        Order order = Order.builder().id(3L).build();
        var pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        Page<Order> orders = new PageImpl<>(List.of(order), pageable, 1);
        when(orderService.getAll(pageable)).thenReturn(orders);
        when(orderItemService.getOrderItems(3L)).thenReturn(List.of());

        var response = orderController.getAll(pageable);

        assertEquals(1, response.getContent().size());
        assertEquals(1, response.getTotalElements());
        verify(orderItemService).getOrderItems(3L);
        verify(orderMapper).toResponse(order, List.of());
    }

    @Test
    void getOpen_delegatesToService() {
        orderController.getOpen();

        verify(orderService).getOpenOrders();
    }

    @Test
    void getByWaiter_delegatesWaiterId() {
        orderController.getByWaiter(4L);

        verify(orderService).getWaiterOrders(4L);
    }

    @Test
    void getById_mapsOrderAndItems() {
        Order order = Order.builder().id(3L).build();
        when(orderService.getOrder(3L)).thenReturn(order);
        when(orderItemService.getOrderItems(3L)).thenReturn(List.of());

        orderController.getById(3L);

        verify(orderItemService).getOrderItems(3L);
        verify(orderMapper).toResponse(order, List.of());
    }

    @Test
    void create_usesAuthenticatedWaiterAndReturnsCreated() {
        Order order = Order.builder().id(3L).build();
        OrderCreateRequest request = new OrderCreateRequest(8L, List.of(new OrderItemCreateRequest(10L, 2)));
        when(currentUserService.currentUserId()).thenReturn(4L);
        when(orderService.createOrder(8L, 4L, request.items())).thenReturn(order);
        when(orderItemService.getOrderItems(3L)).thenReturn(List.of());

        var response = orderController.create(request);

        assertEquals(201, response.getStatusCode().value());
        verify(orderService).createOrder(8L, 4L, request.items());
        verify(orderItemService).getOrderItems(3L);
        verify(orderMapper).toResponse(order, List.of());
    }

    @Test
    void close_returnsNoContentAndDelegatesId() {
        var response = orderController.close(3L);

        assertEquals(204, response.getStatusCode().value());
        verify(orderService).closeOrder(3L);
    }

    @Test
    void cancel_returnsNoContentAndDelegatesId() {
        var response = orderController.cancel(3L);

        assertEquals(204, response.getStatusCode().value());
        verify(orderService).cancelOrder(3L);
    }
}
