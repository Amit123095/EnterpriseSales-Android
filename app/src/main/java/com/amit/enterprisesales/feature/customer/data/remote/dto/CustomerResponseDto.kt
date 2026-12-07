package com.amit.enterprisesales.feature.customer.data.remote.dto

data class CustomerResponseDto(
    val id: String,
    val customerCode: String,
    val companyName: String,
    val contactPerson: String,
    val email: String?,
    val phone: String,
    val address: String?,
    val city: String?,
    val state: String?,
    val country: String?,
    val postalCode: String?,
    val createdBy: String,
    val active: Boolean,
    val createdAt: String,
    val updatedAt: String
)
