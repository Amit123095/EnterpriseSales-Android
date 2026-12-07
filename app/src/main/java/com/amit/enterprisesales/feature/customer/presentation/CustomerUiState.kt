package com.amit.enterprisesales.feature.customer.presentation

import com.amit.enterprisesales.feature.customer.domain.model.Customer

data class CustomerUiState(
    val isLoading: Boolean = false,
    val customers: List<Customer> = emptyList(),
    val errorMessage: String? = null,
    val isCreateSuccess: Boolean = false
)