package com.rms.restaurant_management_system.order.controller;

import com.rms.restaurant_management_system.order.dto.OrderCreateRequest;
import com.rms.restaurant_management_system.order.dto.OrderResponse;
import com.rms.restaurant_management_system.order.model.Order;
import com.rms.restaurant_management_system.order.service.OrderService;
import com.rms.restaurant_management_system.order.order_item.service.OrderItemService;
import com.rms.restaurant_management_system.auth.service.CurrentUserService;
import com.rms.restaurant_management_system.order.mapper.OrderMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderItemService orderItemService;
    private final OrderMapper orderMapper;
    private final CurrentUserService currentUserService;

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER', 'CHEF')")
    public Page<OrderResponse> getAll(
            @PageableDefault(size = 20, sort = {"createdAt", "id"}, direction = Sort.Direction.DESC)
            Pageable pageable) {
        return orderService.getAll(pageable).map(this::toResponse);
    }

    @GetMapping("/open")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER', 'CHEF')")
    public List<OrderResponse> getOpen() {
        return orderService.getOpenOrders().stream().map(this::toResponse).toList();
    }

    @GetMapping("/waiter/{waiterId}")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER')")
    public List<OrderResponse> getByWaiter(@PathVariable Long waiterId) {
        return orderService.getWaiterOrders(waiterId).stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER', 'CHEF')")
    public OrderResponse getById(@PathVariable Long id) {
        return toResponse(orderService.getOrder(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('WAITER')")
    public ResponseEntity<OrderResponse> create(
            @Valid @RequestBody OrderCreateRequest request) {
        Long waiterId = currentUserService.currentUserId();
        Order order = orderService.createOrder(request.tableId(), waiterId, request.items());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(order));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER')")
    public ResponseEntity<Void> close(@PathVariable Long id) {
        orderService.closeOrder(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('MANAGER', 'WAITER')")
    public ResponseEntity<Void> cancel(@PathVariable Long id) {
        orderService.cancelOrder(id);
        return ResponseEntity.noContent().build();
    }

    private OrderResponse toResponse(Order order) {
        return orderMapper.toResponse(order, orderItemService.getOrderItems(order.getId()));
    }
}