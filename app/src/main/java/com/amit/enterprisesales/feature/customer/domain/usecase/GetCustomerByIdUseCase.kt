package com.amit.enterprisesales.feature.customer.domain.usecase

import com.amit.enterprisesales.feature.customer.domain.model.Customer
import com.amit.enterprisesales.feature.customer.domain.repository.CustomerRepository
import javax.inject.Inject

class GetCustomerByIdUseCase @Inject constructor(
    private val repository: CustomerRepository
) {
    suspend operator fun invoke(id: String): Result<Customer> {
        return repository.getCustomerById(id)
    }
}