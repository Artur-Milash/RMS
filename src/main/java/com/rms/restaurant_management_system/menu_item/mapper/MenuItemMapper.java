package com.rms.restaurant_management_system.menu_item.mapper;

import com.rms.restaurant_management_system.menu_item.dto.MenuItemCreateRequest;
import com.rms.restaurant_management_system.menu_item.dto.MenuItemResponse;
import com.rms.restaurant_management_system.menu_item.dto.MenuItemUpdateRequest;
import com.rms.restaurant_management_system.menu_item.model.MenuItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface MenuItemMapper {

    @Mapping(target = "id", source = "item.id")
    @Mapping(target = "name", source = "item.name")
    @Mapping(target = "description", source = "item.description")
    @Mapping(target = "price", source = "item.price")
    @Mapping(target = "active", source = "item.active")
    @Mapping(target = "available", expression = "java(item.isActive() && available)")
    MenuItemResponse toResponse(MenuItem item, boolean available);

    @Mapping(target = "id", ignore = true)
    MenuItem toEntity(MenuItemCreateRequest request);

    @Mapping(target = "id", ignore = true)
    void updateEntity(MenuItemUpdateRequest request, @MappingTarget MenuItem item);
}
