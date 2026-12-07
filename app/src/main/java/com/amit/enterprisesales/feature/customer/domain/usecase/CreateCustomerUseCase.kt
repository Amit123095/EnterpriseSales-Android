package com.amit.enterprisesales.feature.customer.domain.usecase

import com.amit.enterprisesales.feature.customer.domain.model.CreateCustomer
import com.amit.enterprisesales.feature.customer.domain.model.Customer
import com.amit.enterprisesales.feature.customer.domain.repository.CustomerRepository
import javax.inject.Inject

class CreateCustomerUseCase @Inject constructor(
    private val repository: CustomerRepository
) {
    suspend operator fun invoke(
        customer: CreateCustomer
    ): Result<Customer> {
        return repository.createCustomer(customer)
    }
}