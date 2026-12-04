package com.amit.enterprisesales.feature.authentication.domain.model

data class AuthUser(
    val id: String,
    val name: String,
    val email: String,
    val role: String
)
