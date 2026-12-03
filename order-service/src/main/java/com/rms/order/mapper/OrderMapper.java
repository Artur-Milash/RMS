package com.rms.order.mapper;

import com.rms.order.dto.OrderResponses;
import com.rms.order.model.OrderEntity;
import com.rms.order.model.OrderItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderMapper {
    private final OrderItemMapper orderItemMapper;

    public OrderMapper(OrderItemMapper orderItemMapper) {
        this.orderItemMapper = orderItemMapper;
    }

    public OrderResponses.Order toResponse(OrderEntity order, List<OrderItem> items) {
        return new OrderResponses.Order(
                order.getId(),
                order.getTableId(),
                order.getWaiterId(),
                order.getCreatedAt(),
                order.getStatus(),
                items.stream().map(orderItemMapper::toResponse).toList()
        );
    }
}
