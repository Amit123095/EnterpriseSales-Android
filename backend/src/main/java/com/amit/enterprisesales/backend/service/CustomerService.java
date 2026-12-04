package com.amit.enterprisesales.backend.service;

import com.amit.enterprisesales.backend.dto.customer.CustomerRequest;
import com.amit.enterprisesales.backend.dto.customer.CustomerResponse;
import com.amit.enterprisesales.backend.entity.Customer;
import com.amit.enterprisesales.backend.entity.User;
import com.amit.enterprisesales.backend.repository.CustomerRepository;
import com.amit.enterprisesales.backend.repository.UserRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.UUID;
import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;

    public CustomerService(
            CustomerRepository customerRepository,
            UserRepository userRepository
    ) {
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CustomerResponse createCustomer(
            CustomerRequest request,
            UUID authenticatedUserId
    ) {

        String customerCode = request.customerCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (customerRepository.existsByCustomerCodeIgnoreCase(customerCode)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A customer with this customer code already exists"
            );
        }

        User createdBy = userRepository.findById(authenticatedUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"
                ));

        Customer customer = new Customer();

        customer.setCustomerCode(customerCode);
        customer.setCompanyName(request.companyName().trim());
        customer.setContactPerson(request.contactPerson().trim());
        customer.setEmail(request.email());
        customer.setPhone(request.phone().trim());
        customer.setAddress(request.address());
        customer.setCity(request.city());
        customer.setState(request.state());
        customer.setCountry(request.country());
        customer.setPostalCode(request.postalCode());
        customer.setCreatedBy(createdBy);
        customer.setActive(true);

        try {
            Customer savedCustomer = customerRepository.saveAndFlush(customer);

            return mapToResponse(savedCustomer);

        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A customer with this customer code already exists"
            );
        }
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> getCustomers(UUID authenticatedUserId) {

        return customerRepository
                .findAllByCreatedBy_IdOrderByCreatedAtDesc(authenticatedUserId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(
            UUID customerId,
            UUID authenticatedUserId
    ) {

        Customer customer = customerRepository
                .findByIdAndCreatedBy_Id(customerId, authenticatedUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found"
                ));

        return mapToResponse(customer);
    }

    private CustomerResponse mapToResponse(Customer customer) {

        return new CustomerResponse(
                customer.getId(),
                customer.getCustomerCode(),
                customer.getCompanyName(),
                customer.getContactPerson(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getAddress(),
                customer.getCity(),
                customer.getState(),
                customer.getCountry(),
                customer.getPostalCode(),
                customer.getCreatedBy().getId(),
                customer.isActive(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }
}