package com.amit.enterprisesales.backend.service;

import com.amit.enterprisesales.backend.dto.customer.CustomerRequest;
import com.amit.enterprisesales.backend.dto.customer.CustomerResponse;
import com.amit.enterprisesales.backend.entity.Customer;
import com.amit.enterprisesales.backend.entity.User;
import com.amit.enterprisesales.backend.repository.CustomerRepository;
import com.amit.enterprisesales.backend.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomerService customerService;

    private UUID userId;
    private UUID customerId;
    private User user;
    private CustomerRequest request;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        customerId = UUID.randomUUID();

        user = mock(User.class);

        request = new CustomerRequest(
                "  cust-001  ",
                "  Acme Technologies  ",
                "  John Smith  ",
                "john@acme.com",
                "  9876543210  ",
                "123 Business Street",
                "Mumbai",
                "Maharashtra",
                "India",
                "400001"
        );
    }

    @Test
    void createCustomer_shouldSaveCustomerAndReturnResponse() {

        when(user.getId()).thenReturn(userId);

        when(customerRepository.existsByCustomerCodeIgnoreCase("CUST-001"))
                .thenReturn(false);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(customerRepository.saveAndFlush(any(Customer.class)))
                .thenAnswer(invocation -> {
                    Customer customer = invocation.getArgument(0);

                    OffsetDateTime now = OffsetDateTime.now();

                    ReflectionTestUtils.setField(customer, "id", customerId);
                    ReflectionTestUtils.setField(customer, "createdAt", now);
                    ReflectionTestUtils.setField(customer, "updatedAt", now);

                    return customer;
                });

        CustomerResponse response =
                customerService.createCustomer(request, userId);

        assertNotNull(response);
        assertEquals(customerId, response.id());
        assertEquals("CUST-001", response.customerCode());
        assertEquals("Acme Technologies", response.companyName());
        assertEquals("John Smith", response.contactPerson());
        assertEquals("john@acme.com", response.email());
        assertEquals("9876543210", response.phone());
        assertEquals(userId, response.createdBy());
        assertTrue(response.active());
        assertNotNull(response.createdAt());
        assertNotNull(response.updatedAt());

        ArgumentCaptor<Customer> customerCaptor =
                ArgumentCaptor.forClass(Customer.class);

        verify(customerRepository).saveAndFlush(customerCaptor.capture());

        Customer savedCustomer = customerCaptor.getValue();

        assertEquals("CUST-001", savedCustomer.getCustomerCode());
        assertEquals("Acme Technologies", savedCustomer.getCompanyName());
        assertEquals("John Smith", savedCustomer.getContactPerson());
        assertEquals("9876543210", savedCustomer.getPhone());
        assertSame(user, savedCustomer.getCreatedBy());
        assertTrue(savedCustomer.isActive());

        verify(customerRepository)
                .existsByCustomerCodeIgnoreCase("CUST-001");

        verify(userRepository).findById(userId);
    }

    @Test
    void createCustomer_shouldRejectDuplicateCustomerCode() {

        when(customerRepository.existsByCustomerCodeIgnoreCase("CUST-001"))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> customerService.createCustomer(request, userId)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(customerRepository, never()).saveAndFlush(any());
        verifyNoInteractions(userRepository);
    }

    @Test
    void createCustomer_shouldRejectMissingAuthenticatedUser() {

        when(customerRepository.existsByCustomerCodeIgnoreCase("CUST-001"))
                .thenReturn(false);

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> customerService.createCustomer(request, userId)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verify(customerRepository, never()).saveAndFlush(any());
    }

    @Test
    void getCustomerById_shouldReturnCustomerWhenOwnedByUser() {

        when(user.getId()).thenReturn(userId);

        Customer customer = new Customer();

        customer.setCustomerCode("CUST-001");
        customer.setCompanyName("Acme Technologies");
        customer.setContactPerson("John Smith");
        customer.setEmail("john@acme.com");
        customer.setPhone("9876543210");
        customer.setCreatedBy(user);
        customer.setActive(true);

        ReflectionTestUtils.setField(customer, "id", customerId);

        OffsetDateTime now = OffsetDateTime.now();

        ReflectionTestUtils.setField(customer, "createdAt", now);
        ReflectionTestUtils.setField(customer, "updatedAt", now);

        when(customerRepository.findByIdAndCreatedBy_Id(customerId, userId))
                .thenReturn(Optional.of(customer));

        CustomerResponse response = customerService.getCustomerById(
                customerId,
                userId
        );

        assertNotNull(response);
        assertEquals(customerId, response.id());
        assertEquals("CUST-001", response.customerCode());
        assertEquals("Acme Technologies", response.companyName());
        assertEquals("John Smith", response.contactPerson());
        assertEquals(userId, response.createdBy());
        assertTrue(response.active());

        verify(customerRepository)
                .findByIdAndCreatedBy_Id(customerId, userId);
    }

    @Test
    void getCustomerById_shouldReturnNotFoundWhenCustomerDoesNotBelongToUser() {

        when(customerRepository.findByIdAndCreatedBy_Id(customerId, userId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> customerService.getCustomerById(customerId, userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(customerRepository)
                .findByIdAndCreatedBy_Id(customerId, userId);
    }

    @Test
    void createCustomer_shouldHandleDatabaseDuplicateConflict() {

        when(customerRepository.existsByCustomerCodeIgnoreCase("CUST-001"))
                .thenReturn(false);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(customerRepository.saveAndFlush(any(Customer.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate customer code"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> customerService.createCustomer(request, userId)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(customerRepository).saveAndFlush(any(Customer.class));
    }

    @Test
    void getCustomers_shouldReturnOnlyCustomersOwnedByUser() {

        when(customerRepository.findAllByCreatedBy_IdOrderByCreatedAtDesc(userId))
                .thenReturn(java.util.List.of());

        var response = customerService.getCustomers(userId);

        assertNotNull(response);
        assertTrue(response.isEmpty());

        verify(customerRepository)
                .findAllByCreatedBy_IdOrderByCreatedAtDesc(userId);
    }
}