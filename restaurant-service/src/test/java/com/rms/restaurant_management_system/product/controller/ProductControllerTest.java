package com.rms.restaurant_management_system.product.controller;

import com.rms.restaurant_management_system.product.mapper.ProductMapper;
import com.rms.restaurant_management_system.product.model.Product;
import com.rms.restaurant_management_system.product.service.ProductService;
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
class ProductControllerTest {

    @Mock
    private ProductService productService;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductController productController;

    @Test
    void getAll_delegatesToServiceAndMapper() {
        when(productService.getAll()).thenReturn(List.of());

        productController.getAll();

        verify(productService).getAll();
        verify(productMapper).toResponseList(List.of());
    }

    @Test
    void getById_delegatesIdToService() {
        productController.getById(8L);

        verify(productService).getById(8L);
        verify(productMapper).toResponse(null);
    }

    @Test
    void create_returnsCreatedAndDelegatesRequest() {
        var response = productController.create(null);

        assertEquals(201, response.getStatusCode().value());
        verify(productService).create(null);
        verify(productMapper).toResponse(null);
    }

    @Test
    void update_delegatesIdAndRequest() {
        productController.update(8L, null);

        verify(productService).update(8L, null);
        verify(productMapper).toResponse(null);
    }

    @Test
    void delete_returnsNoContentAndDelegatesId() {
        var response = productController.delete(8L);

        assertEquals(204, response.getStatusCode().value());
        verify(productService).delete(8L);
    }
}
