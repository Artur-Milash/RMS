package com.rms.order.mapper;

import com.rms.order.dto.OrderResponses;
import com.rms.order.model.OrderItem;
import org.springframework.stereotype.Component;

@Component
public class OrderItemMapper {
    public OrderResponses.Item toResponse(OrderItem item) {
        return new OrderResponses.Item(
                item.getId(),
                item.getOrderId(),
                item.getMenuItemId(),
                item.getQuantity(),
                item.getStatus(),
                item.getPriceAtOrder()
        );
    }
}
