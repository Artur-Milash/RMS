package com.rms.order.service;

import com.rms.order.common.exception.OrderConflictException;
import com.rms.order.common.exception.OrderItemNotFoundException;
import com.rms.order.common.exception.OrderNotFoundException;
import com.rms.order.dto.OrderRequests;
import com.rms.order.integration.client.RestaurantClient;
import com.rms.order.model.OrderEntity;
import com.rms.order.model.OrderItem;
import com.rms.order.model.OrderItemStatus;
import com.rms.order.model.OrderStatus;
import com.rms.order.repo.OrderRepository;
import com.rms.order.repo.OrderItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrderItemService {
    private final OrderItemRepository repository;
    private final OrderRepository orderRepository;
    private final RestaurantClient restaurantClient;

    public OrderItemService(
            OrderItemRepository repository,
            OrderRepository orderRepository,
            RestaurantClient restaurantClient
    ) {
        this.repository = repository;
        this.orderRepository = orderRepository;
        this.restaurantClient = restaurantClient;
    }

    @Transactional(readOnly = true)
    public List<OrderItem> getPreparing() {
        return repository.findByStatus(OrderItemStatus.PREPARING);
    }

    @Transactional(readOnly = true)
    public List<OrderItem> getByOrder(Long orderId) {
        return repository.findByOrderId(orderId);
    }

    @Transactional
    public OrderItem addItem(Long orderId, OrderRequests.Item request) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        if (order.getStatus() != OrderStatus.OPEN) {
            throw new OrderConflictException("Items can only be added to open orders");
        }
        RestaurantClient.PriceView price = restaurantClient.getMenuItemPrice(request.menuItemId());
        OrderItem item = new OrderItem();
        item.setOrderId(orderId);
        item.setMenuItemId(request.menuItemId());
        item.setQuantity(request.quantity());
        item.setStatus(OrderItemStatus.PREPARING);
        item.setPriceAtOrder(price.price());
        return repository.save(item);
    }

    @Transactional
    public void markReady(Long id) {
        OrderItem item = repository.findById(id).orElseThrow(() -> new OrderItemNotFoundException(id));
        item.setStatus(OrderItemStatus.READY);
        repository.save(item);
    }

    @Transactional
    public void markServed(Long id) {
        OrderItem item = repository.findById(id).orElseThrow(() -> new OrderItemNotFoundException(id));
        item.setStatus(OrderItemStatus.SERVED);
        repository.save(item);
    }
}
