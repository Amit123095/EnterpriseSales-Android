package com.amit.enterprisesales.feature.authentication.data.local

data class StoredAuthToken(
    val token: String,
    val expiresAtEpochMillis: Long,
    val refreshToken: String,
    val refreshExpiresAtEpochMillis: Long,
    val sessionId: String
)

interface AuthTokenStorage {

    suspend fun saveToken(
        token: String,
        expiresAtEpochMillis: Long,
        refreshToken: String,
        refreshExpiresAtEpochMillis: Long,
        sessionId: String
    )

    suspend fun getToken(): StoredAuthToken?

    suspend fun clearToken()
}