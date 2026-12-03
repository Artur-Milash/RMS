package com.rms.order.service;

import com.rms.order.common.exception.OrderConflictException;
import com.rms.order.common.exception.OrderNotFoundException;
import com.rms.order.dto.OrderRequests;
import com.rms.order.integration.client.RestaurantClient;
import com.rms.order.model.OrderEntity;
import com.rms.order.model.OrderItem;
import com.rms.order.model.OrderItemStatus;
import com.rms.order.model.OrderStatus;
import com.rms.order.messaging.BusinessEventPublisher;
import com.rms.order.repo.OrderItemRepository;
import com.rms.order.repo.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderService {
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final RestaurantClient restaurantClient;
    private final BusinessEventPublisher eventPublisher;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            RestaurantClient restaurantClient,
            BusinessEventPublisher eventPublisher
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.restaurantClient = restaurantClient;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<OrderEntity> getAll() {
        return orderRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<OrderEntity> getOpenOrders() {
        return orderRepository.findByStatus(OrderStatus.OPEN);
    }

    @Transactional(readOnly = true)
    public List<OrderEntity> getByWaiter(Long waiterId) {
        return orderRepository.findByWaiterId(waiterId);
    }

    @Transactional(readOnly = true)
    public OrderEntity getById(Long id) {
        return orderRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Transactional
    public OrderEntity create(OrderRequests.Create request, String accessToken) {
        RestaurantClient.TableView table = restaurantClient.getTable(request.tableId());
        RestaurantClient.UserView waiter = restaurantClient.getCurrentUser(accessToken);
        if (!waiter.active() || !"WAITER".equals(waiter.role())) {
            throw new OrderConflictException("Waiter is not available");
        }
        if (!orderRepository.findByTableIdAndStatus(request.tableId(), OrderStatus.OPEN).isEmpty()) {
            throw new OrderConflictException("Table already has an open order");
        }

        OrderEntity order = new OrderEntity();
        order.setTableId(request.tableId());
        order.setWaiterId(waiter.id());
        order.setCreatedAt(LocalDateTime.now());
        order.setStatus(OrderStatus.OPEN);
        OrderEntity saved = orderRepository.save(order);

        for (OrderRequests.Item itemRequest : request.items()) {
            OrderItem item = new OrderItem();
            item.setOrderId(saved.getId());
            item.setMenuItemId(itemRequest.menuItemId());
            item.setQuantity(itemRequest.quantity());
            item.setStatus(OrderItemStatus.PREPARING);
            item.setPriceAtOrder(restaurantClient.getMenuItemPrice(itemRequest.menuItemId()).price());
            orderItemRepository.save(item);
        }
        eventPublisher.publish(
                "ORDER_CREATED",
                saved.getId(),
                java.util.Map.of(
                        "orderId", saved.getId(),
                        "tableNumber", table.number(),
                        "createdAt", saved.getCreatedAt().toString()
                )
        );
        return saved;
    }

    @Transactional
    public void close(Long id) {
        OrderEntity order = getById(id);
        if (order.getStatus() != OrderStatus.OPEN) {
            throw new OrderConflictException("Order is not open");
        }
        order.setStatus(OrderStatus.CLOSED);
        orderRepository.save(order);
    }

    @Transactional
    public void cancel(Long id) {
        OrderEntity order = getById(id);
        if (order.getStatus() != OrderStatus.OPEN) {
            throw new OrderConflictException("Order is not open");
        }
        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);
    }
}
