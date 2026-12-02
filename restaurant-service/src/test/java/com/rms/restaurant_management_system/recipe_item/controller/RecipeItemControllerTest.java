package com.rms.restaurant_management_system.recipe_item.controller;

import com.rms.restaurant_management_system.recipe_item.mapper.RecipeItemMapper;
import com.rms.restaurant_management_system.recipe_item.service.RecipeItemService;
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
class RecipeItemControllerTest {

    @Mock
    private RecipeItemService recipeItemService;

    @Mock
    private RecipeItemMapper recipeItemMapper;

    @InjectMocks
    private RecipeItemController recipeItemController;

    @Test
    void getAll_delegatesToServiceAndMapper() {
        when(recipeItemService.getAll()).thenReturn(List.of());

        recipeItemController.getAll();

        verify(recipeItemService).getAll();
        verify(recipeItemMapper).toResponseList(List.of());
    }

    @Test
    void getByMenuItem_delegatesMenuItemId() {
        when(recipeItemService.getByMenuItem(6L)).thenReturn(List.of());

        recipeItemController.getByMenuItem(6L);

        verify(recipeItemService).getByMenuItem(6L);
        verify(recipeItemMapper).toResponseList(List.of());
    }

    @Test
    void create_returnsCreatedAndDelegatesRequest() {
        var response = recipeItemController.create(null);

        assertEquals(201, response.getStatusCode().value());
        verify(recipeItemService).create(null);
        verify(recipeItemMapper).toResponse(null);
    }

    @Test
    void update_delegatesIdAndRequest() {
        recipeItemController.update(5L, null);

        verify(recipeItemService).update(5L, null);
        verify(recipeItemMapper).toResponse(null);
    }

    @Test
    void delete_returnsNoContentAndDelegatesId() {
        var response = recipeItemController.delete(5L);

        assertEquals(204, response.getStatusCode().value());
        verify(recipeItemService).delete(5L);
    }
}
