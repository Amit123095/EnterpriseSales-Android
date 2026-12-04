package com.amit.enterprisesales.feature.authentication.domain.repository

import com.amit.enterprisesales.feature.authentication.domain.model.AuthResult
import com.amit.enterprisesales.feature.authentication.domain.model.SessionRestoreResult

interface AuthRepository {

    suspend fun login(
        email: String,
        password: String
    ): AuthResult

    suspend fun restoreSession(): SessionRestoreResult

    suspend fun logout()
}
