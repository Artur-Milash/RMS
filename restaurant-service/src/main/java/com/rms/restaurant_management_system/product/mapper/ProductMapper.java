package com.rms.restaurant_management_system.product.mapper;

import com.rms.restaurant_management_system.product.dto.ProductCreateRequest;
import com.rms.restaurant_management_system.product.dto.ProductResponse;
import com.rms.restaurant_management_system.product.dto.ProductUpdateRequest;
import com.rms.restaurant_management_system.product.model.Product;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ProductMapper {

    ProductResponse toResponse(Product product);

    List<ProductResponse> toResponseList(List<Product> products);

    @Mapping(target = "id", ignore = true)
    Product toEntity(ProductCreateRequest request);

    @Mapping(target = "id", ignore = true)
    void updateEntity(ProductUpdateRequest request, @MappingTarget Product product);
}
