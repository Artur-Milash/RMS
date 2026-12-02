package com.rms.restaurant_management_system.order.order_item.service;

import com.rms.restaurant_management_system.common.exception.InsufficientStockException;
import com.rms.restaurant_management_system.common.exception.InvalidQuantityException;
import com.rms.restaurant_management_system.common.exception.InvalidStateException;
import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.menu_item.model.MenuItem;
import com.rms.restaurant_management_system.menu_item.repo.MenuItemRepository;
import com.rms.restaurant_management_system.order.model.Order;
import com.rms.restaurant_management_system.order.model.OrderStatus;
import com.rms.restaurant_management_system.order.order_item.model.OrderItem;
import com.rms.restaurant_management_system.order.order_item.model.OrderItemStatus;
import com.rms.restaurant_management_system.order.order_item.repo.OrderItemRepository;
import com.rms.restaurant_management_system.order.repo.OrderRepository;
import com.rms.restaurant_management_system.product.model.Product;
import com.rms.restaurant_management_system.product.repo.ProductRepository;
import com.rms.restaurant_management_system.recipe_item.model.RecipeItem;
import com.rms.restaurant_management_system.recipe_item.repo.RecipeItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderItemServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private MenuItemRepository menuItemRepository;

    @Mock
    private RecipeItemRepository recipeItemRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private OrderItemService orderItemService;

    private static Order order(OrderStatus status) {
        return Order.builder().id(1L).status(status).build();
    }

    private static MenuItem menuItem(boolean active) {
        return MenuItem.builder().id(2L).name("Pizza").price(new BigDecimal("12.50")).active(active).build();
    }

    private static Product product(String name, String stock) {
        return Product.builder().id(100L).name(name).stockQuantity(new BigDecimal(stock)).build();
    }

    private static RecipeItem recipeItem(Product product, String required) {
        return RecipeItem.builder().product(product).requiredQuantity(new BigDecimal(required)).build();
    }

    private static OrderItem orderItem(OrderItemStatus status) {
        return OrderItem.builder().id(5L).status(status).build();
    }

    @Test
    void addItem_validRequest_savesPreparingItemAndDecreasesStock() {
        Product flour = product("Flour", "10");
        MenuItem menuItem = menuItem(true);
        Order order = order(OrderStatus.OPEN);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(menuItemRepository.findById(2L)).thenReturn(Optional.of(menuItem));
        when(recipeItemRepository.findByMenuItemId(2L)).thenReturn(List.of(recipeItem(flour, "2")));
        when(orderItemRepository.save(any(OrderItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderItem result = orderItemService.addItem(1L, 2L, 3);

        ArgumentCaptor<OrderItem> captor = ArgumentCaptor.forClass(OrderItem.class);
        verify(orderItemRepository).save(captor.capture());
        assertEquals(order, captor.getValue().getOrder());
        assertEquals(menuItem, captor.getValue().getMenuItem());
        assertEquals(3, captor.getValue().getQuantity());
        assertEquals(OrderItemStatus.PREPARING, captor.getValue().getStatus());
        assertEquals(0, new BigDecimal("12.50").compareTo(captor.getValue().getPriceAtOrder()));
        assertEquals(captor.getValue(), result);
        assertEquals(0, new BigDecimal("4").compareTo(flour.getStockQuantity()));
        verify(productRepository).save(flour);
    }

    @Test
    void addItem_menuItemWithoutRecipe_savesItemWithoutTouchingProducts() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order(OrderStatus.OPEN)));
        when(menuItemRepository.findById(2L)).thenReturn(Optional.of(menuItem(true)));
        when(recipeItemRepository.findByMenuItemId(2L)).thenReturn(List.of());
        when(orderItemRepository.save(any(OrderItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderItem result = orderItemService.addItem(1L, 2L, 1);

        assertEquals(OrderItemStatus.PREPARING, result.getStatus());
        verify(orderItemRepository).save(result);
        verify(productRepository, never()).save(any());
    }

    @Test
    void addItem_stockExactlyEqualsRequired_succeedsAndLeavesZeroStock() {
        Product flour = product("Flour", "6");
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order(OrderStatus.OPEN)));
        when(menuItemRepository.findById(2L)).thenReturn(Optional.of(menuItem(true)));
        when(recipeItemRepository.findByMenuItemId(2L)).thenReturn(List.of(recipeItem(flour, "2")));
        when(orderItemRepository.save(any(OrderItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        orderItemService.addItem(1L, 2L, 3);

        assertEquals(0, BigDecimal.ZERO.compareTo(flour.getStockQuantity()));
        verify(productRepository).save(flour);
        verify(orderItemRepository).save(any(OrderItem.class));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -100})
    void addItem_nonPositiveQuantity_throwsInvalidQuantityException(int quantity) {
        InvalidQuantityException exception =
                assertThrows(InvalidQuantityException.class, () -> orderItemService.addItem(1L, 2L, quantity));

        assertEquals("Quantity must be positive", exception.getMessage());
        verifyNoInteractions(orderRepository, menuItemRepository, recipeItemRepository,
                productRepository, orderItemRepository);
    }

    @Test
    void addItem_orderNotFound_throwsResourceNotFoundException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> orderItemService.addItem(1L, 2L, 1));

        assertEquals("Order not found", exception.getMessage());
        verify(orderItemRepository, never()).save(any());
    }

    @Test
    void addItem_orderNotOpen_throwsInvalidStateException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order(OrderStatus.CLOSED)));

        InvalidStateException exception =
                assertThrows(InvalidStateException.class, () -> orderItemService.addItem(1L, 2L, 1));

        assertEquals("Order is not open", exception.getMessage());
        verify(orderItemRepository, never()).save(any());
    }

    @Test
    void addItem_menuItemNotFound_throwsResourceNotFoundException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order(OrderStatus.OPEN)));
        when(menuItemRepository.findById(2L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> orderItemService.addItem(1L, 2L, 1));

        assertEquals("Menu item not found", exception.getMessage());
        verify(orderItemRepository, never()).save(any());
    }

    @Test
    void addItem_inactiveMenuItem_throwsInvalidStateException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order(OrderStatus.OPEN)));
        when(menuItemRepository.findById(2L)).thenReturn(Optional.of(menuItem(false)));

        InvalidStateException exception =
                assertThrows(InvalidStateException.class, () -> orderItemService.addItem(1L, 2L, 1));

        assertEquals("Menu item is not active", exception.getMessage());
        verify(orderItemRepository, never()).save(any());
    }

    @Test
    void addItem_insufficientStock_throwsInsufficientStockExceptionAndKeepsStock() {
        Product flour = product("Flour", "5");
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order(OrderStatus.OPEN)));
        when(menuItemRepository.findById(2L)).thenReturn(Optional.of(menuItem(true)));
        when(recipeItemRepository.findByMenuItemId(2L)).thenReturn(List.of(recipeItem(flour, "2")));

        InsufficientStockException exception =
                assertThrows(InsufficientStockException.class, () -> orderItemService.addItem(1L, 2L, 3));

        assertEquals("Not enough product: Flour", exception.getMessage());
        assertEquals(0, new BigDecimal("5").compareTo(flour.getStockQuantity()));
        verify(productRepository, never()).save(any());
        verify(orderItemRepository, never()).save(any());
    }

    @Test
    void addItem_secondIngredientInsufficient_doesNotDecreaseFirstIngredient() {
        Product flour = product("Flour", "100");
        Product cheese = product("Cheese", "1");
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order(OrderStatus.OPEN)));
        when(menuItemRepository.findById(2L)).thenReturn(Optional.of(menuItem(true)));
        when(recipeItemRepository.findByMenuItemId(2L))
                .thenReturn(List.of(recipeItem(flour, "2"), recipeItem(cheese, "2")));

        InsufficientStockException exception =
                assertThrows(InsufficientStockException.class, () -> orderItemService.addItem(1L, 2L, 1));

        assertEquals("Not enough product: Cheese", exception.getMessage());
        assertEquals(0, new BigDecimal("100").compareTo(flour.getStockQuantity()));
        verify(productRepository, never()).save(any());
    }

    @Test
    void getOrderItems_orderHasItems_returnsItems() {
        List<OrderItem> items = List.of(orderItem(OrderItemStatus.PREPARING), orderItem(OrderItemStatus.READY));
        when(orderItemRepository.findByOrderId(1L)).thenReturn(items);

        List<OrderItem> result = orderItemService.getOrderItems(1L);

        assertEquals(items, result);
    }

    @Test
    void getOrderItems_orderHasNoItems_returnsEmptyList() {
        when(orderItemRepository.findByOrderId(1L)).thenReturn(List.of());

        List<OrderItem> result = orderItemService.getOrderItems(1L);

        assertTrue(result.isEmpty());
    }

    @Test
    void getPreparingItems_preparingItemsExist_queriesPreparingStatus() {
        List<OrderItem> items = List.of(orderItem(OrderItemStatus.PREPARING));
        when(orderItemRepository.findByStatus(OrderItemStatus.PREPARING)).thenReturn(items);

        List<OrderItem> result = orderItemService.getPreparingItems();

        assertEquals(items, result);
        verify(orderItemRepository).findByStatus(OrderItemStatus.PREPARING);
    }

    @Test
    void getPreparingItems_nothingPreparing_returnsEmptyList() {
        when(orderItemRepository.findByStatus(OrderItemStatus.PREPARING)).thenReturn(List.of());

        List<OrderItem> result = orderItemService.getPreparingItems();

        assertTrue(result.isEmpty());
    }

    @Test
    void markAsReady_preparingItem_setsStatusReady() {
        OrderItem item = orderItem(OrderItemStatus.PREPARING);
        when(orderItemRepository.findById(5L)).thenReturn(Optional.of(item));

        orderItemService.markAsReady(5L);

        assertEquals(OrderItemStatus.READY, item.getStatus());
    }

    @Test
    void markAsReady_itemNotFound_throwsResourceNotFoundException() {
        when(orderItemRepository.findById(5L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> orderItemService.markAsReady(5L));

        assertEquals("Order item not found", exception.getMessage());
    }

    @Test
    void markAsReady_itemAlreadyReady_throwsInvalidStateException() {
        OrderItem item = orderItem(OrderItemStatus.READY);
        when(orderItemRepository.findById(5L)).thenReturn(Optional.of(item));

        InvalidStateException exception =
                assertThrows(InvalidStateException.class, () -> orderItemService.markAsReady(5L));

        assertEquals("Item is not being prepared", exception.getMessage());
        assertEquals(OrderItemStatus.READY, item.getStatus());
    }

    @Test
    void markAsServed_readyItem_setsStatusServed() {
        OrderItem item = orderItem(OrderItemStatus.READY);
        when(orderItemRepository.findById(5L)).thenReturn(Optional.of(item));

        orderItemService.markAsServed(5L);

        assertEquals(OrderItemStatus.SERVED, item.getStatus());
    }

    @Test
    void markAsServed_itemNotFound_throwsResourceNotFoundException() {
        when(orderItemRepository.findById(5L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> orderItemService.markAsServed(5L));

        assertEquals("Order item not found", exception.getMessage());
    }

    @Test
    void markAsServed_itemStillPreparing_throwsInvalidStateException() {
        OrderItem item = orderItem(OrderItemStatus.PREPARING);
        when(orderItemRepository.findById(5L)).thenReturn(Optional.of(item));

        InvalidStateException exception =
                assertThrows(InvalidStateException.class, () -> orderItemService.markAsServed(5L));

        assertEquals("Item is not ready", exception.getMessage());
        assertEquals(OrderItemStatus.PREPARING, item.getStatus());
    }
}
