package com.amit.enterprisesales.feature.authentication.data.remote.interceptor

import com.amit.enterprisesales.feature.authentication.data.local.AuthTokenStorage
import com.amit.enterprisesales.feature.authentication.data.remote.api.AuthApiService
import com.amit.enterprisesales.feature.authentication.data.remote.dto.RefreshTokenRequestDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class TokenAuthenticator @Inject constructor(
    private val tokenStorage: AuthTokenStorage,
    @Named("refreshAuthApiService")
    private val refreshAuthApiService: AuthApiService
) : Authenticator {

    private val refreshLock = Any()

    override fun authenticate(
        route: Route?,
        response: Response
    ): Request? {

        if (responseCount(response) >= 2) {
            return null
        }

        return synchronized(refreshLock) {
            runBlocking(Dispatchers.IO) {

                val storedToken = tokenStorage.getToken()
                    ?: return@runBlocking null

                val requestToken = response.request
                    .header("Authorization")
                    ?.removePrefix("Bearer ")

                // Another request may already have refreshed the token.
                if (requestToken != null && requestToken != storedToken.token) {
                    return@runBlocking response.request.newBuilder()
                        .header(
                            "Authorization",
                            "Bearer ${storedToken.token}"
                        )
                        .build()
                }

                if (
                    storedToken.refreshExpiresAtEpochMillis <=
                    System.currentTimeMillis()
                ) {
                    tokenStorage.clearToken()
                    return@runBlocking null
                }

                try {
                    val refreshedResponse =
                        refreshAuthApiService.refreshToken(
                            RefreshTokenRequestDto(
                                refreshToken = storedToken.refreshToken
                            )
                        )

                    val currentTime = System.currentTimeMillis()

                    val accessExpiry =
                        currentTime + refreshedResponse.expiresIn * 1000L

                    val refreshExpiry =
                        currentTime + refreshedResponse.refreshExpiresIn * 1000L

                    tokenStorage.saveToken(
                        token = refreshedResponse.accessToken,
                        expiresAtEpochMillis = accessExpiry,
                        refreshToken = refreshedResponse.refreshToken,
                        refreshExpiresAtEpochMillis = refreshExpiry,
                        sessionId = refreshedResponse.sessionId
                    )

                    response.request.newBuilder()
                        .header(
                            "Authorization",
                            "Bearer ${refreshedResponse.accessToken}"
                        )
                        .build()

                } catch (exception: HttpException) {

                    if (exception.code() == 401) {
                        tokenStorage.clearToken()
                    }

                    null

                } catch (exception: IOException) {
                    null
                }
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var priorResponse = response.priorResponse

        while (priorResponse != null) {
            count++
            priorResponse = priorResponse.priorResponse
        }

        return count
    }
}
