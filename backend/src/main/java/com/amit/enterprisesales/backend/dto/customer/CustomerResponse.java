package com.amit.enterprisesales.backend.dto.customer;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CustomerResponse(

        UUID id,
        String customerCode,
        String companyName,
        String contactPerson,
        String email,
        String phone,
        String address,
        String city,
        String state,
        String country,
        String postalCode,
        UUID createdBy,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt

) {
}