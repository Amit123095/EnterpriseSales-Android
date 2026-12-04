package com.amit.enterprisesales.feature.authentication.domain.usecase

import com.amit.enterprisesales.feature.authentication.domain.repository.AuthRepository
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {

    suspend operator fun invoke() {
        authRepository.logout()
    }
}
