package com.rms.order.controller;

import com.rms.order.dto.OrderRequests;
import com.rms.order.dto.OrderResponses;
import com.rms.order.mapper.OrderMapper;
import com.rms.order.model.OrderEntity;
import com.rms.order.service.OrderItemService;
import com.rms.order.service.OrderService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;
    private final OrderItemService orderItemService;
    private final OrderMapper orderMapper;

    public OrderController(
            OrderService orderService,
            OrderItemService orderItemService,
            OrderMapper orderMapper
    ) {
        this.orderService = orderService;
        this.orderItemService = orderItemService;
        this.orderMapper = orderMapper;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER', 'CHEF')")
    public List<OrderResponses.Order> getAll() {
        return orderService.getAll().stream().map(this::toResponse).toList();
    }

    @GetMapping("/open")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER', 'CHEF')")
    public List<OrderResponses.Order> getOpen() {
        return orderService.getOpenOrders().stream().map(this::toResponse).toList();
    }

    @GetMapping("/waiter/{waiterId}")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER')")
    public List<OrderResponses.Order> getByWaiter(@PathVariable Long waiterId) {
        return orderService.getByWaiter(waiterId).stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER', 'CHEF')")
    public OrderResponses.Order getById(@PathVariable Long id) {
        return toResponse(orderService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('WAITER')")
    public ResponseEntity<OrderResponses.Order> create(
            @Valid @RequestBody OrderRequests.Create request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        OrderEntity saved = orderService.create(request, jwt.getTokenValue());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER')")
    public ResponseEntity<Void> close(@PathVariable Long id) {
        orderService.close(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER')")
    public ResponseEntity<Void> cancel(@PathVariable Long id) {
        orderService.cancel(id);
        return ResponseEntity.noContent().build();
    }

    private OrderResponses.Order toResponse(OrderEntity order) {
        return orderMapper.toResponse(order, orderItemService.getByOrder(order.getId()));
    }
}
