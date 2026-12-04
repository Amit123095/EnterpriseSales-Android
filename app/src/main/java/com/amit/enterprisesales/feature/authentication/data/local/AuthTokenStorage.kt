package com.amit.enterprisesales.feature.authentication.data.local

data class StoredAuthToken(
    val token: String,
    val expiresAtEpochMillis: Long
)

interface AuthTokenStorage {

    suspend fun saveToken(
        token: String,
        expiresAtEpochMillis: Long
    )

    suspend fun getToken(): StoredAuthToken?

    suspend fun clearToken()
}
