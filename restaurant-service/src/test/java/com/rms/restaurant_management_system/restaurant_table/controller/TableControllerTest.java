package com.rms.restaurant_management_system.restaurant_table.controller;

import com.rms.restaurant_management_system.restaurant_table.mapper.TableMapper;
import com.rms.restaurant_management_system.restaurant_table.service.RestaurantTableService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TableControllerTest {

    @Mock
    private RestaurantTableService tableService;

    @Mock
    private TableMapper tableMapper;

    @InjectMocks
    private TableController tableController;

    @Test
    void getAll_delegatesToServiceAndMapper() {
        when(tableService.getAll()).thenReturn(List.of());

        tableController.getAll();

        verify(tableService).getAll();
        verify(tableMapper).toResponseList(List.of());
    }

    @Test
    void getAvailable_delegatesToServiceAndMapper() {
        when(tableService.getAvailable()).thenReturn(List.of());

        tableController.getAvailable();

        verify(tableService).getAvailable();
        verify(tableMapper).toResponseList(List.of());
    }

    @Test
    void getById_delegatesIdToService() {
        tableController.getById(3L);

        verify(tableService).getById(3L);
        verify(tableMapper).toResponse(null);
    }

    @Test
    void create_returnsCreatedAndDelegatesRequest() {
        var response = tableController.create(null);

        assertEquals(201, response.getStatusCode().value());
        verify(tableService).create(null);
        verify(tableMapper).toResponse(null);
    }

    @Test
    void update_delegatesIdAndRequest() {
        tableController.update(3L, null);

        verify(tableService).update(3L, null);
        verify(tableMapper).toResponse(null);
    }

    @Test
    void delete_returnsNoContentAndDelegatesId() {
        var response = tableController.delete(3L);

        assertEquals(204, response.getStatusCode().value());
        verify(tableService).delete(3L);
    }
}
