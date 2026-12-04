package com.amit.enterprisesales.feature.authentication.domain.model

sealed interface SessionRestoreResult {

    data class Success(
        val session: AuthSession
    ) : SessionRestoreResult

    data object NoSession : SessionRestoreResult

    data class SessionExpired(
        val message: String
    ) : SessionRestoreResult

    data class RetryableFailure(
        val message: String
    ) : SessionRestoreResult
}
