package com.amit.enterprisesales.di

import com.amit.enterprisesales.feature.customer.data.repository.CustomerRepositoryImpl
import com.amit.enterprisesales.feature.customer.domain.repository.CustomerRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CustomerModule {

    @Binds
    @Singleton
    abstract fun bindCustomerRepository(
        implementation: CustomerRepositoryImpl
    ): CustomerRepository
}
