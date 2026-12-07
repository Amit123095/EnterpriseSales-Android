
package com.amit.enterprisesales.feature.customer.data.repository

import com.amit.enterprisesales.feature.customer.data.remote.datasource.CustomerRemoteDataSource
import com.amit.enterprisesales.feature.customer.data.remote.dto.CustomerRequestDto
import com.amit.enterprisesales.feature.customer.domain.model.CreateCustomer
import com.amit.enterprisesales.feature.customer.domain.model.Customer
import com.amit.enterprisesales.feature.customer.domain.repository.CustomerRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomerRepositoryImpl @Inject constructor(
    private val remoteDataSource: CustomerRemoteDataSource
) : CustomerRepository {

    override suspend fun getCustomers(): Result<List<Customer>> {
        return executeResult {
            remoteDataSource.getCustomers().map { it.toDomain() }
        }
    }

    override suspend fun getCustomerById(id: String): Result<Customer> {
        return executeResult {
            remoteDataSource.getCustomerById(id).toDomain()
        }
    }

    override suspend fun createCustomer(
        customer: CreateCustomer
    ): Result<Customer> {
        return executeResult {
            remoteDataSource.createCustomer(
                CustomerRequestDto(
                    customerCode = customer.customerCode,
                    companyName = customer.companyName,
                    contactPerson = customer.contactPerson,
                    email = customer.email,
                    phone = customer.phone,
                    address = customer.address,
                    city = customer.city,
                    state = customer.state,
                    country = customer.country,
                    postalCode = customer.postalCode
                )
            ).toDomain()
        }
    }

    private suspend fun <T> executeResult(
        block: suspend () -> T
    ): Result<T> {
        return try {
            Result.success(block())
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    private fun com.amit.enterprisesales.feature.customer.data.remote.dto.CustomerResponseDto.toDomain(): Customer {
        return Customer(
            id = id,
            customerCode = customerCode,
            companyName = companyName,
            contactPerson = contactPerson,
            email = email,
            phone = phone,
            address = address,
            city = city,
            state = state,
            country = country,
            postalCode = postalCode,
            createdBy = createdBy,
            active = active,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }
}
