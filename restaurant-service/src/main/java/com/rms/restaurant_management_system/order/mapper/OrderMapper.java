package com.rms.restaurant_management_system.order.mapper;

import com.rms.restaurant_management_system.order.dto.OrderResponse;
import com.rms.restaurant_management_system.order.model.Order;
import com.rms.restaurant_management_system.order.order_item.mapper.OrderItemMapper;
import com.rms.restaurant_management_system.order.order_item.model.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring", uses = OrderItemMapper.class)
public interface OrderMapper {

    @Mapping(target = "id", source = "order.id")
    @Mapping(target = "tableId", source = "order.table.id")
    @Mapping(target = "tableNumber", source = "order.table.number")
    @Mapping(target = "waiterId", source = "order.waiter.id")
    @Mapping(target = "waiterName", source = "order.waiter.fullName")
    @Mapping(target = "createdAt", source = "order.createdAt")
    @Mapping(target = "status", source = "order.status")
    @Mapping(target = "items", source = "items")
    OrderResponse toResponse(Order order, List<OrderItem> items);
}
