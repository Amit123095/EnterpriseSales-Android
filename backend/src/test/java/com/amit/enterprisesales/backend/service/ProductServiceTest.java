
package com.amit.enterprisesales.backend.service;

import com.amit.enterprisesales.backend.dto.product.ProductRequest;
import com.amit.enterprisesales.backend.dto.product.ProductResponse;
import com.amit.enterprisesales.backend.entity.Product;
import com.amit.enterprisesales.backend.repository.ProductRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private ProductRequest request;

    @BeforeEach
    void setUp() {
        request = new ProductRequest(
                "PROD-001",
                "  Laptop  ",
                "Business laptop",
                "  Electronics  ",
                new BigDecimal("50000.00"),
                new BigDecimal("18.00"),
                10
        );
    }

    @Test
    void createProduct_shouldCreateProductSuccessfully() {
        when(productRepository.existsByProductCodeIgnoreCase("PROD-001"))
                .thenReturn(false);

        when(productRepository.saveAndFlush(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.createProduct(request);

        assertEquals("PROD-001", response.productCode());
        assertEquals("Laptop", response.productName());
        assertEquals("Electronics", response.category());
        assertEquals(new BigDecimal("50000.00"), response.unitPrice());
        assertEquals(new BigDecimal("18.00"), response.taxRate());
        assertEquals(10, response.stockQuantity());
        assertTrue(response.active());

        verify(productRepository).saveAndFlush(any(Product.class));
    }

    @Test
    void createProduct_shouldRejectDuplicateProductCode() {
        when(productRepository.existsByProductCodeIgnoreCase("PROD-001"))
                .thenReturn(true);

        assertThrows(
                ResponseStatusException.class,
                () -> productService.createProduct(request)
        );

        verify(productRepository, never()).saveAndFlush(any(Product.class));
    }

    @Test
    void createProduct_shouldHandleDatabaseDuplicateConflict() {
        when(productRepository.existsByProductCodeIgnoreCase("PROD-001"))
                .thenReturn(false);

        when(productRepository.saveAndFlush(any(Product.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate code"));

        assertThrows(
                ResponseStatusException.class,
                () -> productService.createProduct(request)
        );
    }

    @Test
    void getProducts_shouldReturnAllProducts() {
        Product product = createProduct("PROD-001", "Laptop", true);

        when(productRepository.findAllByOrderByProductNameAsc())
                .thenReturn(List.of(product));

        List<ProductResponse> responses = productService.getProducts();

        assertEquals(1, responses.size());
        assertEquals("Laptop", responses.get(0).productName());
    }

    @Test
    void getActiveProducts_shouldReturnOnlyActiveProducts() {
        Product product = createProduct("PROD-001", "Laptop", true);

        when(productRepository.findAllByActiveTrueOrderByProductNameAsc())
                .thenReturn(List.of(product));

        List<ProductResponse> responses = productService.getActiveProducts();

        assertEquals(1, responses.size());
        assertTrue(responses.get(0).active());
    }

    @Test
    void getProductById_shouldReturnProduct() {
        UUID id = UUID.randomUUID();
        Product product = createProduct("PROD-001", "Laptop", true);

        when(productRepository.findById(id)).thenReturn(Optional.of(product));

        ProductResponse response = productService.getProductById(id);

        assertEquals("PROD-001", response.productCode());
    }

    @Test
    void getProductById_shouldThrowWhenProductDoesNotExist() {
        UUID id = UUID.randomUUID();

        when(productRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> productService.getProductById(id)
        );
    }

    @Test
    void updateProduct_shouldUpdateExistingProduct() {
        UUID id = UUID.randomUUID();
        Product product = createProduct("PROD-001", "Old Laptop", true);

        when(productRepository.findById(id)).thenReturn(Optional.of(product));
        when(productRepository.findByProductCodeIgnoreCase("PROD-001"))
                .thenReturn(Optional.empty());
        when(productRepository.saveAndFlush(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.updateProduct(id, request);

        assertEquals("Laptop", response.productName());
        assertEquals("Electronics", response.category());
        verify(productRepository).saveAndFlush(product);
    }

    @Test
    void updateProduct_shouldRejectDuplicateProductCode() {
        UUID id = UUID.randomUUID();
        Product product = createProduct("PROD-001", "Laptop", true);

        Product existingProduct = createProduct("PROD-002", "Monitor", true);

        when(productRepository.findById(id)).thenReturn(Optional.of(product));
        when(productRepository.findByProductCodeIgnoreCase("PROD-001"))
                .thenReturn(Optional.of(existingProduct));

        assertThrows(
                ResponseStatusException.class,
                () -> productService.updateProduct(id, request)
        );

        verify(productRepository, never()).saveAndFlush(any(Product.class));
    }

    @Test
    void updateProduct_shouldThrowWhenProductDoesNotExist() {
        UUID id = UUID.randomUUID();

        when(productRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> productService.updateProduct(id, request)
        );
    }

    @Test
    void updateProductStatus_shouldChangeActiveStatus() {
        UUID id = UUID.randomUUID();
        Product product = createProduct("PROD-001", "Laptop", true);

        when(productRepository.findById(id)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        ProductResponse response = productService.updateProductStatus(id, false);

        assertFalse(response.active());
        verify(productRepository).save(product);
    }

    @Test
    void updateProductStatus_shouldThrowWhenProductDoesNotExist() {
        UUID id = UUID.randomUUID();

        when(productRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> productService.updateProductStatus(id, false)
        );
    }

    private Product createProduct(
            String productCode,
            String productName,
            boolean active
    ) {
        Product product = new Product();
        product.setId(UUID.randomUUID());
        product.setProductCode(productCode);
        product.setProductName(productName);
        product.setDescription("Test description");
        product.setCategory("Electronics");
        product.setUnitPrice(new BigDecimal("50000.00"));
        product.setTaxRate(new BigDecimal("18.00"));
        product.setStockQuantity(10);
        product.setActive(active);
        return product;
    }
}
