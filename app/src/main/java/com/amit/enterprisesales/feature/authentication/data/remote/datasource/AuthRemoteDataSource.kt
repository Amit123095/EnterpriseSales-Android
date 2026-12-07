package com.amit.enterprisesales.feature.authentication.data.remote.datasource

import com.amit.enterprisesales.feature.authentication.data.remote.api.AuthApiService
import com.amit.enterprisesales.feature.authentication.data.remote.dto.CurrentUserResponseDto
import com.amit.enterprisesales.feature.authentication.data.remote.dto.LoginRequestDto
import com.amit.enterprisesales.feature.authentication.data.remote.dto.LoginResponseDto
import com.amit.enterprisesales.feature.authentication.data.remote.dto.LogoutRequestDto
import com.amit.enterprisesales.feature.authentication.data.remote.dto.RefreshTokenRequestDto
import javax.inject.Inject

class AuthRemoteDataSource @Inject constructor(
    private val authApiService: AuthApiService
) {

    suspend fun login(
        request: LoginRequestDto
    ): LoginResponseDto {
        return authApiService.login(request)
    }

    suspend fun refreshToken(
        request: RefreshTokenRequestDto
    ): LoginResponseDto {
        return authApiService.refreshToken(request)
    }

    suspend fun getCurrentUser(): CurrentUserResponseDto {
        return authApiService.getCurrentUser()
    }

    suspend fun logout(
        request: LogoutRequestDto
    ) {
        val response = authApiService.logout(request)

        if (!response.isSuccessful) {
            throw retrofit2.HttpException(response)
        }
    }
}