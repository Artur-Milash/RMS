package com.rms.order.controller;

import com.rms.order.dto.OrderResponses;
import com.rms.order.dto.OrderRequests;
import com.rms.order.mapper.OrderItemMapper;
import com.rms.order.service.OrderItemService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/order-items")
public class OrderItemController {
    private final OrderItemService orderItemService;
    private final OrderItemMapper orderItemMapper;

    public OrderItemController(OrderItemService orderItemService, OrderItemMapper orderItemMapper) {
        this.orderItemService = orderItemService;
        this.orderItemMapper = orderItemMapper;
    }

    @GetMapping("/preparing")
    @PreAuthorize("hasAnyRole('MANAGER', 'CHEF')")
    public List<OrderResponses.Item> getPreparing() {
        return orderItemService.getPreparing().stream().map(orderItemMapper::toResponse).toList();
    }

    @GetMapping("/order/{orderId}")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER', 'CHEF')")
    public List<OrderResponses.Item> getByOrder(@PathVariable Long orderId) {
        return orderItemService.getByOrder(orderId).stream().map(orderItemMapper::toResponse).toList();
    }

    @PostMapping("/order/{orderId}")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER')")
    public ResponseEntity<OrderResponses.Item> create(
            @PathVariable Long orderId,
            @Valid @RequestBody OrderRequests.Item request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderItemMapper.toResponse(orderItemService.addItem(orderId, request)));
    }

    @PostMapping("/{id}/ready")
    @PreAuthorize("hasAnyRole('MANAGER', 'CHEF')")
    public ResponseEntity<Void> markReady(@PathVariable Long id) {
        orderItemService.markReady(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/served")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER')")
    public ResponseEntity<Void> markServed(@PathVariable Long id) {
        orderItemService.markServed(id);
        return ResponseEntity.noContent().build();
    }
}
