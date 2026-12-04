package com.amit.enterprisesales.backend.repository;

import com.amit.enterprisesales.backend.entity.Customer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    boolean existsByCustomerCodeIgnoreCase(String customerCode);

    Optional<Customer> findByCustomerCodeIgnoreCase(String customerCode);

    List<Customer> findAllByCreatedBy_IdOrderByCreatedAtDesc(UUID userId);

    Optional<Customer> findByIdAndCreatedBy_Id(
            UUID customerId,
            UUID userId
    );
}
