package com.rms.restaurant_management_system.order.order_item.controller;

import com.rms.restaurant_management_system.order.order_item.dto.OrderItemCreateRequest;
import com.rms.restaurant_management_system.order.order_item.mapper.OrderItemMapper;
import com.rms.restaurant_management_system.order.order_item.service.OrderItemService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderItemControllerTest {

    @Mock
    private OrderItemService orderItemService;

    @Mock
    private OrderItemMapper orderItemMapper;

    @InjectMocks
    private OrderItemController orderItemController;

    @Test
    void getPreparing_delegatesToServiceAndMapper() {
        when(orderItemService.getPreparingItems()).thenReturn(List.of());

        orderItemController.getPreparing();

        verify(orderItemService).getPreparingItems();
        verify(orderItemMapper).toResponseList(List.of());
    }

    @Test
    void getByOrder_delegatesOrderId() {
        when(orderItemService.getOrderItems(3L)).thenReturn(List.of());

        orderItemController.getByOrder(3L);

        verify(orderItemService).getOrderItems(3L);
        verify(orderItemMapper).toResponseList(List.of());
    }

    @Test
    void create_returnsCreatedAndDelegatesRequestValues() {
        var response = orderItemController.create(3L, new OrderItemCreateRequest(7L, 2));

        assertEquals(201, response.getStatusCode().value());
        verify(orderItemService).addItem(3L, 7L, 2);
        verify(orderItemMapper).toResponse(null);
    }

    @Test
    void markReady_returnsNoContentAndDelegatesId() {
        var response = orderItemController.markReady(5L);

        assertEquals(204, response.getStatusCode().value());
        verify(orderItemService).markAsReady(5L);
    }

    @Test
    void markServed_returnsNoContentAndDelegatesId() {
        var response = orderItemController.markServed(5L);

        assertEquals(204, response.getStatusCode().value());
        verify(orderItemService).markAsServed(5L);
    }
}
