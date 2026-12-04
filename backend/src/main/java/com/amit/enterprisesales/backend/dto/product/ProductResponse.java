
package com.amit.enterprisesales.backend.dto.product;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String productCode,
        String productName,
        String description,
        String category,
        BigDecimal unitPrice,
        BigDecimal taxRate,
        Integer stockQuantity,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
