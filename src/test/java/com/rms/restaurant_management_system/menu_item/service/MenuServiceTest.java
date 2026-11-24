package com.rms.restaurant_management_system.menu_item.service;

import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.menu_item.dto.MenuItemCreateRequest;
import com.rms.restaurant_management_system.menu_item.dto.MenuItemUpdateRequest;
import com.rms.restaurant_management_system.menu_item.mapper.MenuItemMapper;
import com.rms.restaurant_management_system.menu_item.model.MenuItem;
import com.rms.restaurant_management_system.menu_item.repo.MenuItemRepository;
import com.rms.restaurant_management_system.product.model.Product;
import com.rms.restaurant_management_system.recipe_item.model.RecipeItem;
import com.rms.restaurant_management_system.recipe_item.repo.RecipeItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MenuServiceTest {

    @Mock
    private MenuItemRepository menuItemRepository;

    @Mock
    private RecipeItemRepository recipeItemRepository;

    @Mock
    private MenuItemMapper menuItemMapper;

    @InjectMocks
    private MenuService menuService;

    private static MenuItem menuItem(Long id, boolean active) {
        return MenuItem.builder().id(id).name("Item " + id).price(BigDecimal.TEN).active(active).build();
    }

    private static RecipeItem recipeItem(String stock, String required) {
        Product product = Product.builder().stockQuantity(new BigDecimal(stock)).build();
        return RecipeItem.builder().product(product).requiredQuantity(new BigDecimal(required)).build();
    }

    @Test
    void getAvailableMenu_mixedStock_returnsOnlyItemsWithEnoughStock() {
        MenuItem available = menuItem(1L, true);
        MenuItem unavailable = menuItem(2L, true);
        when(menuItemRepository.findByActiveTrue()).thenReturn(List.of(available, unavailable));
        when(recipeItemRepository.findByMenuItemId(1L)).thenReturn(List.of(recipeItem("10", "2")));
        when(recipeItemRepository.findByMenuItemId(2L)).thenReturn(List.of(recipeItem("1", "2")));

        List<MenuItem> result = menuService.getAvailableMenu();

        assertEquals(List.of(available), result);
    }

    @Test
    void getAvailableMenu_itemWithoutRecipe_isConsideredAvailable() {
        MenuItem item = menuItem(1L, true);
        when(menuItemRepository.findByActiveTrue()).thenReturn(List.of(item));
        when(recipeItemRepository.findByMenuItemId(1L)).thenReturn(List.of());

        List<MenuItem> result = menuService.getAvailableMenu();

        assertEquals(List.of(item), result);
    }

    @Test
    void getAvailableMenu_noActiveItems_returnsEmptyList() {
        when(menuItemRepository.findByActiveTrue()).thenReturn(List.of());

        List<MenuItem> result = menuService.getAvailableMenu();

        assertTrue(result.isEmpty());
    }

    @Test
    void getAll_itemsExist_returnsAllItems() {
        List<MenuItem> items = List.of(menuItem(1L, true), menuItem(2L, false));
        when(menuItemRepository.findAll()).thenReturn(items);

        List<MenuItem> result = menuService.getAll();

        assertEquals(items, result);
    }

    @Test
    void getAll_noItems_returnsEmptyList() {
        when(menuItemRepository.findAll()).thenReturn(List.of());

        List<MenuItem> result = menuService.getAll();

        assertTrue(result.isEmpty());
    }

    @Test
    void getById_itemExists_returnsItem() {
        MenuItem item = menuItem(1L, true);
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(item));

        MenuItem result = menuService.getById(1L);

        assertSame(item, result);
    }

    @Test
    void getById_itemMissing_throwsResourceNotFoundException() {
        when(menuItemRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> menuService.getById(1L));

        assertEquals("Menu item not found", exception.getMessage());
    }

    @Test
    void create_validRequest_savesEntityMappedFromRequest() {
        MenuItemCreateRequest request = new MenuItemCreateRequest("Soup", "Hot", new BigDecimal("7.00"), true);
        MenuItem mapped = menuItem(null, true);
        MenuItem saved = menuItem(9L, true);
        when(menuItemMapper.toEntity(request)).thenReturn(mapped);
        when(menuItemRepository.save(mapped)).thenReturn(saved);

        MenuItem result = menuService.create(request);

        assertSame(saved, result);
        verify(menuItemRepository).save(mapped);
    }

    @Test
    void update_existingItem_appliesRequestAndSaves() {
        MenuItem item = menuItem(1L, true);
        MenuItemUpdateRequest request = new MenuItemUpdateRequest("Soup", "Hot", new BigDecimal("8.00"), false);
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(item));
        when(menuItemRepository.save(item)).thenReturn(item);

        MenuItem result = menuService.update(1L, request);

        assertSame(item, result);
        verify(menuItemMapper).updateEntity(request, item);
        verify(menuItemRepository).save(item);
    }

    @Test
    void update_itemMissing_throwsAndDoesNotSave() {
        MenuItemUpdateRequest request = new MenuItemUpdateRequest("Soup", "Hot", new BigDecimal("8.00"), false);
        when(menuItemRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> menuService.update(1L, request));

        verify(menuItemMapper, never()).updateEntity(any(), any());
        verify(menuItemRepository, never()).save(any());
    }

    @Test
    void delete_existingItem_deletesIt() {
        MenuItem item = menuItem(1L, true);
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(item));

        menuService.delete(1L);

        verify(menuItemRepository).delete(item);
    }

    @Test
    void delete_itemMissing_throwsAndDeletesNothing() {
        when(menuItemRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> menuService.delete(1L));

        verify(menuItemRepository, never()).delete(any());
    }

    @Test
    void isAvailable_activeItemWithEnoughStock_returnsTrue() {
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(menuItem(1L, true)));
        when(recipeItemRepository.findByMenuItemId(1L)).thenReturn(List.of(recipeItem("5", "2")));

        boolean result = menuService.isAvailable(1L);

        assertTrue(result);
    }

    @Test
    void isAvailable_stockExactlyEqualsRequired_returnsTrue() {
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(menuItem(1L, true)));
        when(recipeItemRepository.findByMenuItemId(1L)).thenReturn(List.of(recipeItem("2", "2")));

        boolean result = menuService.isAvailable(1L);

        assertTrue(result);
    }

    @Test
    void isAvailable_stockBelowRequired_returnsFalse() {
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(menuItem(1L, true)));
        when(recipeItemRepository.findByMenuItemId(1L)).thenReturn(List.of(recipeItem("1", "2")));

        boolean result = menuService.isAvailable(1L);

        assertFalse(result);
    }

    @Test
    void isAvailable_inactiveItem_returnsFalse() {
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(menuItem(1L, false)));

        boolean result = menuService.isAvailable(1L);

        assertFalse(result);
    }

    @Test
    void isAvailable_itemMissing_throwsResourceNotFoundException() {
        when(menuItemRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> menuService.isAvailable(1L));
    }
}
