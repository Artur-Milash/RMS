package com.rms.restaurant_management_system.product.service;

import com.rms.restaurant_management_system.common.exception.BusinessConflictException;
import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.product.dto.ProductCreateRequest;
import com.rms.restaurant_management_system.product.dto.ProductUpdateRequest;
import com.rms.restaurant_management_system.product.mapper.ProductMapper;
import com.rms.restaurant_management_system.product.model.Product;
import com.rms.restaurant_management_system.product.model.ProductUnit;
import com.rms.restaurant_management_system.product.repo.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductService productService;

    private static Product product(Long id, String name) {
        return Product.builder().id(id).name(name).unit(ProductUnit.KG).stockQuantity(BigDecimal.TEN).build();
    }

    private static ProductCreateRequest createRequest() {
        return new ProductCreateRequest("Flour", ProductUnit.KG, BigDecimal.TEN);
    }

    private static ProductUpdateRequest updateRequest() {
        return new ProductUpdateRequest("Flour", ProductUnit.KG, BigDecimal.TEN);
    }

    @Test
    void getAll_productsExist_returnsAllProducts() {
        List<Product> products = List.of(product(1L, "Flour"), product(2L, "Sugar"));
        when(productRepository.findAll()).thenReturn(products);

        List<Product> result = productService.getAll();

        assertEquals(products, result);
    }

    @Test
    void getAll_noProducts_returnsEmptyList() {
        when(productRepository.findAll()).thenReturn(List.of());

        List<Product> result = productService.getAll();

        assertTrue(result.isEmpty());
    }

    @Test
    void getById_productExists_returnsProduct() {
        Product product = product(1L, "Flour");
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        Product result = productService.getById(1L);

        assertSame(product, result);
    }

    @Test
    void getById_productMissing_throwsResourceNotFoundException() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> productService.getById(1L));

        assertEquals("Product not found", exception.getMessage());
    }

    @Test
    void create_uniqueName_savesMappedEntity() {
        ProductCreateRequest request = createRequest();
        Product mapped = product(null, "Flour");
        Product saved = product(1L, "Flour");
        when(productRepository.existsByName("Flour")).thenReturn(false);
        when(productMapper.toEntity(request)).thenReturn(mapped);
        when(productRepository.save(mapped)).thenReturn(saved);

        Product result = productService.create(request);

        assertSame(saved, result);
        verify(productRepository).save(mapped);
    }

    @Test
    void create_duplicateName_throwsBusinessConflictExceptionAndDoesNotSave() {
        when(productRepository.existsByName("Flour")).thenReturn(true);

        BusinessConflictException exception =
                assertThrows(BusinessConflictException.class, () -> productService.create(createRequest()));

        assertEquals("Product name already exists", exception.getMessage());
        verify(productRepository, never()).save(any());
    }

    @Test
    void update_nameNotUsed_appliesRequestAndSaves() {
        Product product = product(1L, "Old");
        ProductUpdateRequest request = updateRequest();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.findByName("Flour")).thenReturn(Optional.empty());
        when(productRepository.save(product)).thenReturn(product);

        Product result = productService.update(1L, request);

        assertSame(product, result);
        verify(productMapper).updateEntity(request, product);
        verify(productRepository).save(product);
    }

    @Test
    void update_nameBelongsToSameProduct_allowsUpdate() {
        Product product = product(1L, "Flour");
        ProductUpdateRequest request = updateRequest();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.findByName("Flour")).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        Product result = productService.update(1L, request);

        assertSame(product, result);
        verify(productMapper).updateEntity(request, product);
    }

    @Test
    void update_nameUsedByAnotherProduct_throwsBusinessConflictExceptionAndDoesNotSave() {
        Product product = product(1L, "Old");
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.findByName("Flour")).thenReturn(Optional.of(product(2L, "Flour")));

        BusinessConflictException exception =
                assertThrows(BusinessConflictException.class, () -> productService.update(1L, updateRequest()));

        assertEquals("Product name already exists", exception.getMessage());
        verify(productMapper, never()).updateEntity(any(), any());
        verify(productRepository, never()).save(any());
    }

    @Test
    void update_productMissing_throwsResourceNotFoundException() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.update(1L, updateRequest()));

        verify(productRepository, never()).save(any());
    }

    @Test
    void delete_productExists_deletesIt() {
        Product product = product(1L, "Flour");
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.delete(1L);

        verify(productRepository).delete(product);
    }

    @Test
    void delete_productMissing_throwsAndDeletesNothing() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.delete(1L));

        verify(productRepository, never()).delete(any());
    }
}
