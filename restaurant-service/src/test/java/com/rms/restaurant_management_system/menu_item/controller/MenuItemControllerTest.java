package com.rms.restaurant_management_system.menu_item.controller;

import com.rms.restaurant_management_system.menu_item.mapper.MenuItemMapper;
import com.rms.restaurant_management_system.menu_item.model.MenuItem;
import com.rms.restaurant_management_system.menu_item.service.MenuService;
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
class MenuItemControllerTest {

    @Mock
    private MenuService menuService;

    @Mock
    private MenuItemMapper menuItemMapper;

    @InjectMocks
    private MenuItemController menuItemController;

    @Test
    void getAll_mapsItemsWithTheirAvailability() {
        MenuItem item = MenuItem.builder().id(2L).build();
        when(menuService.getAll()).thenReturn(List.of(item));
        when(menuService.isAvailable(2L)).thenReturn(true);

        var response = menuItemController.getAll();

        assertEquals(1, response.size());
        verify(menuItemMapper).toResponse(item, true);
    }

    @Test
    void getAvailable_mapsAvailableItemsWithoutRepeatingAvailabilityLookup() {
        MenuItem item = MenuItem.builder().id(2L).build();
        when(menuService.getAvailableMenu()).thenReturn(List.of(item));

        var response = menuItemController.getAvailable();

        assertEquals(1, response.size());
        verify(menuItemMapper).toResponse(item, true);
    }

    @Test
    void getById_looksUpAvailabilityAndMapsItem() {
        MenuItem item = MenuItem.builder().id(2L).build();
        when(menuService.getById(2L)).thenReturn(item);
        when(menuService.isAvailable(2L)).thenReturn(false);

        menuItemController.getById(2L);

        verify(menuService).isAvailable(2L);
        verify(menuItemMapper).toResponse(item, false);
    }

    @Test
    void create_returnsCreatedAndMapsCreatedItem() {
        MenuItem item = MenuItem.builder().id(2L).build();
        when(menuService.create(null)).thenReturn(item);
        when(menuService.isAvailable(2L)).thenReturn(false);

        var response = menuItemController.create(null);

        assertEquals(201, response.getStatusCode().value());
        verify(menuService).create(null);
        verify(menuItemMapper).toResponse(item, false);
    }

    @Test
    void update_delegatesIdAndMapsUpdatedItem() {
        MenuItem item = MenuItem.builder().id(2L).build();
        when(menuService.update(2L, null)).thenReturn(item);
        when(menuService.isAvailable(2L)).thenReturn(true);

        menuItemController.update(2L, null);

        verify(menuService).update(2L, null);
        verify(menuItemMapper).toResponse(item, true);
    }

    @Test
    void delete_returnsNoContentAndDelegatesId() {
        var response = menuItemController.delete(2L);

        assertEquals(204, response.getStatusCode().value());
        verify(menuService).delete(2L);
    }
}
