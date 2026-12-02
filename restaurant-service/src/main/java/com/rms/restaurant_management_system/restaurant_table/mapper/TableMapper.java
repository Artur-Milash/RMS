package com.rms.restaurant_management_system.restaurant_table.mapper;

import com.rms.restaurant_management_system.restaurant_table.dto.TableCreateRequest;
import com.rms.restaurant_management_system.restaurant_table.dto.TableResponse;
import com.rms.restaurant_management_system.restaurant_table.dto.TableUpdateRequest;
import com.rms.restaurant_management_system.restaurant_table.model.RestaurantTable;
import com.rms.restaurant_management_system.restaurant_table.model.TableStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring", imports = TableStatus.class)
public interface TableMapper {

    TableResponse toResponse(RestaurantTable table);

    List<TableResponse> toResponseList(List<RestaurantTable> tables);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", expression = "java(TableStatus.FREE)")
    RestaurantTable toEntity(TableCreateRequest request);

    @Mapping(target = "id", ignore = true)
    void updateEntity(TableUpdateRequest request, @MappingTarget RestaurantTable table);
}
