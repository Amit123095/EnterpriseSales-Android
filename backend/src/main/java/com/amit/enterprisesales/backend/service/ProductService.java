
package com.amit.enterprisesales.backend.service;

import com.amit.enterprisesales.backend.dto.product.ProductRequest;
import com.amit.enterprisesales.backend.dto.product.ProductResponse;
import com.amit.enterprisesales.backend.entity.Product;
import com.amit.enterprisesales.backend.repository.ProductRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public ProductResponse createProduct(ProductRequest request) {

        String productCode = request.productCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (productRepository.existsByProductCodeIgnoreCase(productCode)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Product code already exists"
            );
        }

        Product product = new Product();
        applyRequest(product, request, productCode);

        try {
            Product savedProduct = productRepository.saveAndFlush(product);
            return toResponse(savedProduct);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Product code already exists"
            );
        }
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getProducts() {
        return productRepository.findAllByOrderByProductNameAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getActiveProducts() {
        return productRepository.findAllByActiveTrueOrderByProductNameAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(UUID id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));

        return toResponse(product);
    }

    public ProductResponse updateProduct(UUID id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));

        String productCode = request.productCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        productRepository.findByProductCodeIgnoreCase(productCode)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Product code already exists"
                    );
                });

        applyRequest(product, request, productCode);

        try {
            Product updatedProduct = productRepository.saveAndFlush(product);
            return toResponse(updatedProduct);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Product code already exists"
            );
        }
    }

    public ProductResponse updateProductStatus(UUID id, boolean active) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));

        product.setActive(active);

        return toResponse(productRepository.save(product));
    }

    private void applyRequest(
            Product product,
            ProductRequest request,
            String productCode
    ) {
        product.setProductCode(productCode);
        product.setProductName(request.productName().trim());
        product.setDescription(request.description());
        product.setCategory(request.category().trim());
        product.setUnitPrice(request.unitPrice());
        product.setTaxRate(request.taxRate());
        product.setStockQuantity(request.stockQuantity());
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getProductCode(),
                product.getProductName(),
                product.getDescription(),
                product.getCategory(),
                product.getUnitPrice(),
                product.getTaxRate(),
                product.getStockQuantity(),
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
