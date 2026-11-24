package com.rms.restaurant_management_system.supply.service;

import com.rms.restaurant_management_system.common.exception.ForbiddenOperationException;
import com.rms.restaurant_management_system.common.exception.InvalidQuantityException;
import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.product.model.Product;
import com.rms.restaurant_management_system.product.repo.ProductRepository;
import com.rms.restaurant_management_system.supply.model.Supply;
import com.rms.restaurant_management_system.supply.repo.SupplyRepository;
import com.rms.restaurant_management_system.user.model.User;
import com.rms.restaurant_management_system.user.model.UserRole;
import com.rms.restaurant_management_system.user.repo.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SupplyServiceTest {

    @Mock
    private SupplyRepository supplyRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SupplyService supplyService;

    private static Product product(String stock) {
        return Product.builder().id(1L).name("Flour").stockQuantity(new BigDecimal(stock)).build();
    }

    private static User user(UserRole role, boolean active) {
        return User.builder().id(2L).role(role).active(active).build();
    }

    @Test
    void getAll_suppliesExist_returnsAll() {
        List<Supply> supplies = List.of(Supply.builder().id(1L).build());
        when(supplyRepository.findAll()).thenReturn(supplies);

        List<Supply> result = supplyService.getAll();

        assertEquals(supplies, result);
    }

    @Test
    void getAll_noSupplies_returnsEmptyList() {
        when(supplyRepository.findAll()).thenReturn(List.of());

        List<Supply> result = supplyService.getAll();

        assertTrue(result.isEmpty());
    }

    @Test
    void getByProduct_productHasSupplies_returnsThem() {
        List<Supply> supplies = List.of(Supply.builder().id(1L).build());
        when(supplyRepository.findByProductId(1L)).thenReturn(supplies);

        List<Supply> result = supplyService.getByProduct(1L);

        assertEquals(supplies, result);
    }

    @Test
    void getByProduct_productHasNoSupplies_returnsEmptyList() {
        when(supplyRepository.findByProductId(1L)).thenReturn(List.of());

        List<Supply> result = supplyService.getByProduct(1L);

        assertTrue(result.isEmpty());
    }

    @Test
    void getByUser_userHasSupplies_returnsThem() {
        List<Supply> supplies = List.of(Supply.builder().id(1L).build());
        when(supplyRepository.findByUserId(2L)).thenReturn(supplies);

        List<Supply> result = supplyService.getByUser(2L);

        assertEquals(supplies, result);
    }

    @Test
    void getByUser_userHasNoSupplies_returnsEmptyList() {
        when(supplyRepository.findByUserId(2L)).thenReturn(List.of());

        List<Supply> result = supplyService.getByUser(2L);

        assertTrue(result.isEmpty());
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"MANAGER", "CHEF"})
    void addSupply_managerOrChef_increasesStockAndSavesSupply(UserRole role) {
        Product product = product("5");
        User user = user(role, true);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(supplyRepository.save(any(Supply.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Supply result = supplyService.addSupply(1L, 2L, new BigDecimal("2.5"));

        ArgumentCaptor<Supply> captor = ArgumentCaptor.forClass(Supply.class);
        verify(supplyRepository).save(captor.capture());
        verify(productRepository).save(product);
        assertSame(product, captor.getValue().getProduct());
        assertSame(user, captor.getValue().getUser());
        assertEquals(0, new BigDecimal("2.5").compareTo(captor.getValue().getAddedQuantity()));
        assertNotNull(captor.getValue().getSupplyDate());
        assertEquals(0, new BigDecimal("7.5").compareTo(product.getStockQuantity()));
        assertSame(captor.getValue(), result);
    }

    @Test
    void addSupply_smallestPositiveQuantity_isAccepted() {
        Product product = product("0");
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(UserRole.MANAGER, true)));
        when(supplyRepository.save(any(Supply.class))).thenAnswer(invocation -> invocation.getArgument(0));

        supplyService.addSupply(1L, 2L, new BigDecimal("0.001"));

        assertEquals(0, new BigDecimal("0.001").compareTo(product.getStockQuantity()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "-0.5"})
    void addSupply_nonPositiveQuantity_throwsInvalidQuantityException(String quantity) {
        InvalidQuantityException exception = assertThrows(InvalidQuantityException.class,
                () -> supplyService.addSupply(1L, 2L, new BigDecimal(quantity)));

        assertEquals("Quantity must be positive", exception.getMessage());
        verifyNoInteractions(productRepository, userRepository, supplyRepository);
    }

    @Test
    void addSupply_productMissing_throwsResourceNotFoundException() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> supplyService.addSupply(1L, 2L, BigDecimal.ONE));

        assertEquals("Product not found", exception.getMessage());
        verify(supplyRepository, never()).save(any());
    }

    @Test
    void addSupply_userMissing_throwsResourceNotFoundException() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product("5")));
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> supplyService.addSupply(1L, 2L, BigDecimal.ONE));

        assertEquals("User not found", exception.getMessage());
        verify(supplyRepository, never()).save(any());
    }

    @Test
    void addSupply_inactiveUser_throwsForbiddenOperationExceptionAndKeepsStock() {
        Product product = product("5");
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(UserRole.MANAGER, false)));

        ForbiddenOperationException exception = assertThrows(ForbiddenOperationException.class,
                () -> supplyService.addSupply(1L, 2L, BigDecimal.ONE));

        assertEquals("User is not active", exception.getMessage());
        assertEquals(0, new BigDecimal("5").compareTo(product.getStockQuantity()));
        verify(productRepository, never()).save(any());
        verify(supplyRepository, never()).save(any());
    }

    @Test
    void addSupply_waiterRole_throwsForbiddenOperationExceptionAndKeepsStock() {
        Product product = product("5");
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(UserRole.WAITER, true)));

        ForbiddenOperationException exception = assertThrows(ForbiddenOperationException.class,
                () -> supplyService.addSupply(1L, 2L, BigDecimal.ONE));

        assertEquals("Only manager or chef can add supplies", exception.getMessage());
        assertEquals(0, new BigDecimal("5").compareTo(product.getStockQuantity()));
        verify(productRepository, never()).save(any());
        verify(supplyRepository, never()).save(any());
    }
}
