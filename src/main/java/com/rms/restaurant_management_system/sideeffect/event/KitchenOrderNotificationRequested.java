package com.rms.restaurant_management_system.sideeffect.event;

import java.time.LocalDateTime;
import java.util.List;

public record KitchenOrderNotificationRequested(
        Long orderId,
        Integer tableNumber,
        LocalDateTime createdAt,
        List<Item> items
) {
    public KitchenOrderNotificationRequested {
        items = List.copyOf(items);
    }

    public record Item(String name, Integer quantity) {
    }
}
