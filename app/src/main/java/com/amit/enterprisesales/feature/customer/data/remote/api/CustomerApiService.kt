package com.amit.enterprisesales.feature.customer.data.remote.api

import com.amit.enterprisesales.feature.customer.data.remote.dto.CustomerRequestDto
import com.amit.enterprisesales.feature.customer.data.remote.dto.CustomerResponseDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface CustomerApiService {

    @GET("api/v1/customers")
    suspend fun getCustomers(): List<CustomerResponseDto>

    @GET("api/v1/customers/{id}")
    suspend fun getCustomerById(
        @Path("id") id: String
    ): CustomerResponseDto

    @POST("api/v1/customers")
    suspend fun createCustomer(
        @Body request: CustomerRequestDto
    ): CustomerResponseDto
}
