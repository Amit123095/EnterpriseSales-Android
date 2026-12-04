package com.amit.enterprisesales.backend.controller;

import com.amit.enterprisesales.backend.dto.customer.CustomerRequest;
import com.amit.enterprisesales.backend.dto.customer.CustomerResponse;
import com.amit.enterprisesales.backend.service.CustomerService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.util.List;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> createCustomer(
            @Valid @RequestBody CustomerRequest request,
            Authentication authentication
    ) {

        Object authenticatedUserDetails = authentication.getDetails();

        if (!(authenticatedUserDetails instanceof UUID authenticatedUserId)) {
            throw new IllegalStateException(
                    "Authenticated user ID is unavailable"
            );
        }

        CustomerResponse response = customerService.createCustomer(
                request,
                authenticatedUserId
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<CustomerResponse>> getCustomers(
            Authentication authentication
    ) {

        Object authenticatedUserDetails = authentication.getDetails();

        if (!(authenticatedUserDetails instanceof UUID authenticatedUserId)) {
            throw new IllegalStateException(
                    "Authenticated user ID is unavailable"
            );
        }

        List<CustomerResponse> customers = customerService.getCustomers(
                authenticatedUserId
        );

        return ResponseEntity.ok(customers);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomerResponse> getCustomerById(
            @PathVariable UUID id,
            Authentication authentication
    ) {

        Object authenticatedUserDetails = authentication.getDetails();

        if (!(authenticatedUserDetails instanceof UUID authenticatedUserId)) {
            throw new IllegalStateException(
                    "Authenticated user ID is unavailable"
            );
        }

        CustomerResponse customer = customerService.getCustomerById(
                id,
                authenticatedUserId
        );

        return ResponseEntity.ok(customer);
    }
}