
package com.amit.enterprisesales.backend.controller;

import com.amit.enterprisesales.backend.dto.product.ProductRequest;
import com.amit.enterprisesales.backend.dto.product.ProductResponse;
import com.amit.enterprisesales.backend.service.ProductService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private ProductService productService;

    @InjectMocks
    private ProductController productController;

    private ProductRequest request;
    private ProductResponse response;

    @BeforeEach
    void setUp() {
        request = new ProductRequest(
                "PROD-001",
                "Laptop",
                "Business laptop",
                "Electronics",
                new BigDecimal("50000.00"),
                new BigDecimal("18.00"),
                10
        );

        response = new ProductResponse(
                UUID.randomUUID(),
                "PROD-001",
                "Laptop",
                "Business laptop",
                "Electronics",
                new BigDecimal("50000.00"),
                new BigDecimal("18.00"),
                10,
                true,
                OffsetDateTime.now(),
                OffsetDateTime.now()
        );
    }

    @Test
    void createProduct_shouldReturnCreated() {
        when(productService.createProduct(request)).thenReturn(response);

        ResponseEntity<ProductResponse> result =
                productController.createProduct(request);

        assertEquals(HttpStatus.CREATED, result.getStatusCode());
        assertEquals(response, result.getBody());

        verify(productService).createProduct(request);
    }

    @Test
    void getProducts_shouldReturnAllProducts() {
        when(productService.getProducts()).thenReturn(List.of(response));

        ResponseEntity<List<ProductResponse>> result =
                productController.getProducts(false);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(1, result.getBody().size());

        verify(productService).getProducts();
        verify(productService, never()).getActiveProducts();
    }

    @Test
    void getProducts_shouldReturnActiveProductsWhenActiveOnlyIsTrue() {
        when(productService.getActiveProducts()).thenReturn(List.of(response));

        ResponseEntity<List<ProductResponse>> result =
                productController.getProducts(true);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(1, result.getBody().size());

        verify(productService).getActiveProducts();
        verify(productService, never()).getProducts();
    }

    @Test
    void getProductById_shouldReturnProduct() {
        UUID id = response.id();

        when(productService.getProductById(id)).thenReturn(response);

        ResponseEntity<ProductResponse> result =
                productController.getProductById(id);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(response, result.getBody());

        verify(productService).getProductById(id);
    }

    @Test
    void updateProduct_shouldReturnUpdatedProduct() {
        UUID id = response.id();

        when(productService.updateProduct(id, request)).thenReturn(response);

        ResponseEntity<ProductResponse> result =
                productController.updateProduct(id, request);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(response, result.getBody());

        verify(productService).updateProduct(id, request);
    }

    @Test
    void updateProductStatus_shouldReturnUpdatedStatus() {
        UUID id = response.id();

        ProductResponse inactiveResponse = new ProductResponse(
                response.id(),
                response.productCode(),
                response.productName(),
                response.description(),
                response.category(),
                response.unitPrice(),
                response.taxRate(),
                response.stockQuantity(),
                false,
                response.createdAt(),
                response.updatedAt()
        );

        when(productService.updateProductStatus(id, false))
                .thenReturn(inactiveResponse);

        ResponseEntity<ProductResponse> result =
                productController.updateProductStatus(id, false);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertNotNull(result.getBody());
        assertFalse(result.getBody().active());

        verify(productService).updateProductStatus(id, false);
    }
}