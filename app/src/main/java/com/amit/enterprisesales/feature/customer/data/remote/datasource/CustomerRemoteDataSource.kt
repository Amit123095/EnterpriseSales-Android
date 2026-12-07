package com.amit.enterprisesales.feature.customer.data.remote.datasource

import com.amit.enterprisesales.feature.customer.data.remote.api.CustomerApiService
import com.amit.enterprisesales.feature.customer.data.remote.dto.CustomerRequestDto
import com.amit.enterprisesales.feature.customer.data.remote.dto.CustomerResponseDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomerRemoteDataSource @Inject constructor(
    private val customerApiService: CustomerApiService
) {

    suspend fun getCustomers(): List<CustomerResponseDto> {
        return customerApiService.getCustomers()
    }

    suspend fun getCustomerById(id: String): CustomerResponseDto {
        return customerApiService.getCustomerById(id)
    }

    suspend fun createCustomer(
        request: CustomerRequestDto
    ): CustomerResponseDto {
        return customerApiService.createCustomer(request)
    }
}
