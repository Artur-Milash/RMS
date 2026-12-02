package com.rms.restaurant_management_system.recipe_item.service;

import com.rms.restaurant_management_system.common.exception.BusinessConflictException;
import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.menu_item.model.MenuItem;
import com.rms.restaurant_management_system.menu_item.repo.MenuItemRepository;
import com.rms.restaurant_management_system.product.model.Product;
import com.rms.restaurant_management_system.product.repo.ProductRepository;
import com.rms.restaurant_management_system.recipe_item.dto.RecipeItemCreateRequest;
import com.rms.restaurant_management_system.recipe_item.dto.RecipeItemUpdateRequest;
import com.rms.restaurant_management_system.recipe_item.model.RecipeItem;
import com.rms.restaurant_management_system.recipe_item.repo.RecipeItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecipeItemServiceTest {

    @Mock
    private RecipeItemRepository recipeItemRepository;

    @Mock
    private MenuItemRepository menuItemRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private RecipeItemService recipeItemService;

    private static MenuItem menuItem(Long id) {
        return MenuItem.builder().id(id).name("Pizza").build();
    }

    private static Product product(Long id) {
        return Product.builder().id(id).name("Product " + id).build();
    }

    private static RecipeItem recipeItem(Long id, MenuItem menuItem, Product product) {
        return RecipeItem.builder().id(id).menuItem(menuItem).product(product)
                .requiredQuantity(BigDecimal.ONE).build();
    }

    @Test
    void getAll_recipeItemsExist_returnsAll() {
        List<RecipeItem> items = List.of(recipeItem(1L, menuItem(1L), product(10L)));
        when(recipeItemRepository.findAll()).thenReturn(items);

        List<RecipeItem> result = recipeItemService.getAll();

        assertEquals(items, result);
    }

    @Test
    void getAll_noRecipeItems_returnsEmptyList() {
        when(recipeItemRepository.findAll()).thenReturn(List.of());

        List<RecipeItem> result = recipeItemService.getAll();

        assertTrue(result.isEmpty());
    }

    @Test
    void getByMenuItem_menuItemExists_returnsItsRecipe() {
        List<RecipeItem> items = List.of(recipeItem(1L, menuItem(1L), product(10L)));
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(menuItem(1L)));
        when(recipeItemRepository.findByMenuItemId(1L)).thenReturn(items);

        List<RecipeItem> result = recipeItemService.getByMenuItem(1L);

        assertEquals(items, result);
    }

    @Test
    void getByMenuItem_menuItemMissing_throwsResourceNotFoundException() {
        when(menuItemRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> recipeItemService.getByMenuItem(1L));

        assertEquals("Menu item not found", exception.getMessage());
        verify(recipeItemRepository, never()).findByMenuItemId(any());
    }

    @Test
    void create_validRequest_savesRecipeItemWithMenuItemProductAndQuantity() {
        MenuItem menuItem = menuItem(1L);
        Product product = product(10L);
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(menuItem));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(recipeItemRepository.existsByMenuItemIdAndProductId(1L, 10L)).thenReturn(false);
        when(recipeItemRepository.save(any(RecipeItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RecipeItem result = recipeItemService.create(new RecipeItemCreateRequest(1L, 10L, new BigDecimal("2.5")));

        ArgumentCaptor<RecipeItem> captor = ArgumentCaptor.forClass(RecipeItem.class);
        verify(recipeItemRepository).save(captor.capture());
        assertSame(menuItem, captor.getValue().getMenuItem());
        assertSame(product, captor.getValue().getProduct());
        assertEquals(0, new BigDecimal("2.5").compareTo(captor.getValue().getRequiredQuantity()));
        assertSame(captor.getValue(), result);
    }

    @Test
    void create_menuItemMissing_throwsResourceNotFoundException() {
        when(menuItemRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> recipeItemService.create(new RecipeItemCreateRequest(1L, 10L, BigDecimal.ONE)));

        assertEquals("Menu item not found", exception.getMessage());
        verify(recipeItemRepository, never()).save(any());
    }

    @Test
    void create_productMissing_throwsResourceNotFoundException() {
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(menuItem(1L)));
        when(productRepository.findById(10L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> recipeItemService.create(new RecipeItemCreateRequest(1L, 10L, BigDecimal.ONE)));

        assertEquals("Product not found", exception.getMessage());
        verify(recipeItemRepository, never()).save(any());
    }

    @Test
    void create_productAlreadyInRecipe_throwsBusinessConflictException() {
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(menuItem(1L)));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product(10L)));
        when(recipeItemRepository.existsByMenuItemIdAndProductId(1L, 10L)).thenReturn(true);

        assertThrows(BusinessConflictException.class,
                () -> recipeItemService.create(new RecipeItemCreateRequest(1L, 10L, BigDecimal.ONE)));

        verify(recipeItemRepository, never()).save(any());
    }

    @Test
    void update_differentUnusedProduct_updatesProductAndQuantity() {
        RecipeItem existing = recipeItem(1L, menuItem(1L), product(10L));
        Product newProduct = product(20L);
        when(recipeItemRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(productRepository.findById(20L)).thenReturn(Optional.of(newProduct));
        when(recipeItemRepository.existsByMenuItemIdAndProductId(1L, 20L)).thenReturn(false);
        when(recipeItemRepository.save(existing)).thenReturn(existing);

        RecipeItem result = recipeItemService.update(1L, new RecipeItemUpdateRequest(20L, new BigDecimal("3")));

        assertSame(newProduct, result.getProduct());
        assertEquals(0, new BigDecimal("3").compareTo(result.getRequiredQuantity()));
        verify(recipeItemRepository).save(existing);
    }

    @Test
    void update_sameProduct_allowsQuantityChange() {
        Product product = product(10L);
        RecipeItem existing = recipeItem(1L, menuItem(1L), product);
        when(recipeItemRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(recipeItemRepository.existsByMenuItemIdAndProductId(1L, 10L)).thenReturn(true);
        when(recipeItemRepository.save(existing)).thenReturn(existing);

        RecipeItem result = recipeItemService.update(1L, new RecipeItemUpdateRequest(10L, new BigDecimal("4")));

        assertSame(product, result.getProduct());
        assertEquals(0, new BigDecimal("4").compareTo(result.getRequiredQuantity()));
        verify(recipeItemRepository).save(existing);
    }

    @Test
    void update_productUsedByAnotherRecipeItem_throwsBusinessConflictException() {
        RecipeItem existing = recipeItem(1L, menuItem(1L), product(10L));
        when(recipeItemRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(productRepository.findById(20L)).thenReturn(Optional.of(product(20L)));
        when(recipeItemRepository.existsByMenuItemIdAndProductId(1L, 20L)).thenReturn(true);

        assertThrows(BusinessConflictException.class,
                () -> recipeItemService.update(1L, new RecipeItemUpdateRequest(20L, BigDecimal.ONE)));

        assertEquals(10L, existing.getProduct().getId());
        verify(recipeItemRepository, never()).save(any());
    }

    @Test
    void update_recipeItemMissing_throwsResourceNotFoundException() {
        when(recipeItemRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> recipeItemService.update(1L, new RecipeItemUpdateRequest(20L, BigDecimal.ONE)));

        assertEquals("Recipe item not found", exception.getMessage());
        verify(recipeItemRepository, never()).save(any());
    }

    @Test
    void update_productMissing_throwsResourceNotFoundException() {
        when(recipeItemRepository.findById(1L))
                .thenReturn(Optional.of(recipeItem(1L, menuItem(1L), product(10L))));
        when(productRepository.findById(20L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> recipeItemService.update(1L, new RecipeItemUpdateRequest(20L, BigDecimal.ONE)));

        assertEquals("Product not found", exception.getMessage());
        verify(recipeItemRepository, never()).save(any());
    }

    @Test
    void delete_recipeItemExists_deletesIt() {
        RecipeItem existing = recipeItem(1L, menuItem(1L), product(10L));
        when(recipeItemRepository.findById(1L)).thenReturn(Optional.of(existing));

        recipeItemService.delete(1L);

        verify(recipeItemRepository).delete(existing);
    }

    @Test
    void delete_recipeItemMissing_throwsAndDeletesNothing() {
        when(recipeItemRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> recipeItemService.delete(1L));

        verify(recipeItemRepository, never()).delete(any());
    }
}
