package com.rms.order.service;

import com.rms.order.common.exception.OrderConflictException;
import com.rms.order.common.exception.OrderNotFoundException;
import com.rms.order.dto.OrderRequests;
import com.rms.order.integration.port.TableLookup;
import com.rms.order.integration.port.UserLookup;
import com.rms.order.integration.port.PriceLookup;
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
    private final TableLookup tableLookup;
    private final UserLookup userLookup;
    private final PriceLookup priceLookup;
    private final BusinessEventPublisher eventPublisher;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            TableLookup tableLookup,
            UserLookup userLookup,
            PriceLookup priceLookup,
            BusinessEventPublisher eventPublisher
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.tableLookup = tableLookup;
        this.userLookup = userLookup;
        this.priceLookup = priceLookup;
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
        TableLookup.TableView table = tableLookup.findTable(request.tableId())
                .orElseThrow(() -> new com.rms.order.integration.exception.LookupNotFoundException("Table not found"));
        UserLookup.UserView waiter = userLookup.findCurrentUser(accessToken)
                .orElseThrow(() -> new com.rms.order.integration.exception.LookupNotFoundException("User not found"));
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
            item.setPriceAtOrder(priceLookup.findMenuItemPrice(itemRequest.menuItemId())
                    .orElseThrow(() -> new com.rms.order.integration.exception.LookupNotFoundException("Menu item not found"))
                    .price());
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
