package com.rms.order.dto;

import com.rms.order.model.OrderItemStatus;
import com.rms.order.model.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OrderResponses {
    public record Order(
            Long id,
            Long tableId,
            Long waiterId,
            LocalDateTime createdAt,
            OrderStatus status,
            List<Item> items
    ) {
    }

    public record Item(
            Long id,
            Long orderId,
            Long menuItemId,
            Integer quantity,
            OrderItemStatus status,
            BigDecimal priceAtOrder
    ) {
    }
}
