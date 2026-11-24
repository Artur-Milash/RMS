package com.rms.restaurant_management_system.bill.mapper;

import com.rms.restaurant_management_system.bill.dto.BillResponse;
import com.rms.restaurant_management_system.bill.model.Bill;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface BillMapper {

    @Mapping(target = "orderId", source = "order.id")
    BillResponse toResponse(Bill bill);

    List<BillResponse> toResponseList(List<Bill> bills);
}
