package com.amit.enterprisesales.app.presentation

import com.amit.enterprisesales.feature.authentication.domain.model.AuthSession

sealed interface AppUiState {

    data object CheckingSession : AppUiState

    data object Unauthenticated : AppUiState

    data class Authenticated(
        val session: AuthSession
    ) : AppUiState

    data class SessionVerificationFailed(
        val message: String
    ) : AppUiState
}
