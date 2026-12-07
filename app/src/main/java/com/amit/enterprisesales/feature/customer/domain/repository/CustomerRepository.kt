package com.amit.enterprisesales.feature.customer.domain.repository
import com.amit.enterprisesales.feature.customer.domain.model.Customer
import com.amit.enterprisesales.feature.customer.domain.model.CreateCustomer

interface CustomerRepository {

    suspend fun getCustomers(): Result<List<Customer>>

    suspend fun getCustomerById(id: String): Result<Customer>

    suspend fun createCustomer(customer: CreateCustomer): Result<Customer>
}

