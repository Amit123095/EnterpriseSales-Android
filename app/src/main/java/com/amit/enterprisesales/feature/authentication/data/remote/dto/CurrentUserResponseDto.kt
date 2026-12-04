package com.amit.enterprisesales.feature.authentication.data.remote.dto

data class CurrentUserResponseDto(
    val userId: String,
    val fullName: String,
    val email: String,
    val role: String
)
