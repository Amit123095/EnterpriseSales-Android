package com.amit.enterprisesales.feature.authentication.data.remote.api

import com.amit.enterprisesales.feature.authentication.data.remote.dto.CurrentUserResponseDto
import com.amit.enterprisesales.feature.authentication.data.remote.dto.LoginRequestDto
import com.amit.enterprisesales.feature.authentication.data.remote.dto.LoginResponseDto
import com.amit.enterprisesales.feature.authentication.data.remote.dto.RefreshTokenRequestDto
import com.amit.enterprisesales.feature.authentication.data.remote.dto.LogoutRequestDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApiService {

    @POST("api/v1/auth/login")
    suspend fun login(
        @Body request: LoginRequestDto
    ): LoginResponseDto

    @POST("api/v1/auth/refresh")
    suspend fun refreshToken(
        @Body request: RefreshTokenRequestDto
    ): LoginResponseDto

    @GET("api/v1/auth/me")
    suspend fun getCurrentUser(): CurrentUserResponseDto

    @POST("api/v1/auth/logout")
    suspend fun logout(
        @Body request: LogoutRequestDto
    ): retrofit2.Response<Unit>
}
