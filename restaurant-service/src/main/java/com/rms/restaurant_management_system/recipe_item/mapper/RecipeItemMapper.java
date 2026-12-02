package com.rms.restaurant_management_system.recipe_item.mapper;

import com.rms.restaurant_management_system.recipe_item.dto.RecipeItemResponse;
import com.rms.restaurant_management_system.recipe_item.model.RecipeItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface RecipeItemMapper {

    @Mapping(target = "menuItemId", source = "menuItem.id")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "unit", source = "product.unit")
    RecipeItemResponse toResponse(RecipeItem item);

    List<RecipeItemResponse> toResponseList(List<RecipeItem> items);
}
