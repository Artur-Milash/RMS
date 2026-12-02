package com.rms.restaurant_management_system.supply.controller;

import com.rms.restaurant_management_system.auth.service.CurrentUserService;
import com.rms.restaurant_management_system.supply.dto.SupplyCreateRequest;
import com.rms.restaurant_management_system.supply.mapper.SupplyMapper;
import com.rms.restaurant_management_system.supply.model.Supply;
import com.rms.restaurant_management_system.supply.service.SupplyService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SupplyControllerTest {

    @Mock
    private SupplyService supplyService;

    @Mock
    private SupplyMapper supplyMapper;

    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private SupplyController supplyController;

    @Test
    void getAll_delegatesToServiceAndMapper() {
        when(supplyService.getAll()).thenReturn(java.util.List.of());

        supplyController.getAll();

        verify(supplyService).getAll();
        verify(supplyMapper).toResponseList(java.util.List.of());
    }

    @Test
    void getByProduct_delegatesProductId() {
        when(supplyService.getByProduct(4L)).thenReturn(java.util.List.of());

        supplyController.getByProduct(4L);

        verify(supplyService).getByProduct(4L);
        verify(supplyMapper).toResponseList(java.util.List.of());
    }

    @Test
    void getByUser_delegatesUserId() {
        when(supplyService.getByUser(6L)).thenReturn(java.util.List.of());

        supplyController.getByUser(6L);

        verify(supplyService).getByUser(6L);
        verify(supplyMapper).toResponseList(java.util.List.of());
    }

    @Test
    void create_usesAuthenticatedUserAndReturnsCreated() {
        SupplyCreateRequest request = new SupplyCreateRequest(4L, new BigDecimal("2.50"));
        when(currentUserService.currentUserId()).thenReturn(6L);

        var response = supplyController.create(request);

        assertEquals(201, response.getStatusCode().value());
        verify(supplyService).addSupply(4L, 6L, new BigDecimal("2.50"));
        verify(supplyMapper).toResponse(null);
    }
}
