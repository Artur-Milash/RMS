package com.rms.restaurant_management_system.order.order_item.mapper;

import com.rms.restaurant_management_system.order.order_item.dto.OrderItemResponse;
import com.rms.restaurant_management_system.order.order_item.model.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OrderItemMapper {

    @Mapping(target = "menuItemId", source = "menuItem.id")
    @Mapping(target = "menuItemName", source = "menuItem.name")
    @Mapping(target = "totalPrice",
            expression = "java(item.getPriceAtOrder().multiply(java.math.BigDecimal.valueOf(item.getQuantity())))")
    OrderItemResponse toResponse(OrderItem item);

    List<OrderItemResponse> toResponseList(List<OrderItem> items);
}
