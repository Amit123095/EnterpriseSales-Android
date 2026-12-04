package com.amit.enterprisesales.feature.authentication.domain.usecase

import com.amit.enterprisesales.feature.authentication.domain.model.SessionRestoreResult
import com.amit.enterprisesales.feature.authentication.domain.repository.AuthRepository
import javax.inject.Inject

class RestoreSessionUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {

    suspend operator fun invoke(): SessionRestoreResult {
        return authRepository.restoreSession()
    }
}
