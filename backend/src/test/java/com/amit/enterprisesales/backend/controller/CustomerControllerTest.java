
package com.amit.enterprisesales.backend.controller;

import com.amit.enterprisesales.backend.dto.customer.CustomerRequest;
import com.amit.enterprisesales.backend.dto.customer.CustomerResponse;
import com.amit.enterprisesales.backend.service.CustomerService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerControllerTest {

    @Mock
    private CustomerService customerService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private CustomerController customerController;

    private UUID userId;
    private UUID customerId;
    private CustomerResponse customerResponse;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        customerId = UUID.randomUUID();

        customerResponse = new CustomerResponse(
                customerId,
                "CUST-TEST-001",
                "Test Technologies",
                "Test Contact",
                "test@example.com",
                "9876543210",
                "Test Address",
                "Chennai",
                "Tamil Nadu",
                "India",
                "600001",
                userId,
                true,
                null,
                null
        );

        when(authentication.getDetails()).thenReturn(userId);
    }

    @Test
    void createCustomerShouldReturn201() {
        CustomerRequest request = new CustomerRequest(
                "CUST-TEST-001",
                "Test Technologies",
                "Test Contact",
                "test@example.com",
                "9876543210",
                "Test Address",
                "Chennai",
                "Tamil Nadu",
                "India",
                "600001"
        );

        when(customerService.createCustomer(request, userId))
                .thenReturn(customerResponse);

        ResponseEntity<CustomerResponse> response =
                customerController.createCustomer(request, authentication);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(customerId, response.getBody().id());

        verify(customerService).createCustomer(request, userId);
    }

    @Test
    void getCustomersShouldReturn200() {
        when(customerService.getCustomers(userId))
                .thenReturn(List.of(customerResponse));

        ResponseEntity<List<CustomerResponse>> response =
                customerController.getCustomers(authentication);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());

        verify(customerService).getCustomers(userId);
    }

    @Test
    void getCustomerByIdShouldReturn200() {
        when(customerService.getCustomerById(customerId, userId))
                .thenReturn(customerResponse);

        ResponseEntity<CustomerResponse> response =
                customerController.getCustomerById(customerId, authentication);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(customerId, response.getBody().id());

        verify(customerService).getCustomerById(customerId, userId);
    }

    @Test
    void createCustomerShouldRejectMissingUserId() {
        when(authentication.getDetails()).thenReturn("invalid-user-id");

        CustomerRequest request = new CustomerRequest(
                "CUST-TEST-001",
                "Test Technologies",
                "Test Contact",
                "test@example.com",
                "9876543210",
                "Test Address",
                "Chennai",
                "Tamil Nadu",
                "India",
                "600001"
        );

        assertThrows(
                IllegalStateException.class,
                () -> customerController.createCustomer(request, authentication)
        );

        verifyNoInteractions(customerService);
    }
}
