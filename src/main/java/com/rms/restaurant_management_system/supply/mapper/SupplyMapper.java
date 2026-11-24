package com.rms.restaurant_management_system.supply.mapper;

import com.rms.restaurant_management_system.supply.dto.SupplyResponse;
import com.rms.restaurant_management_system.supply.model.Supply;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface SupplyMapper {

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "userName", source = "user.fullName")
    SupplyResponse toResponse(Supply supply);

    List<SupplyResponse> toResponseList(List<Supply> supplies);
}
