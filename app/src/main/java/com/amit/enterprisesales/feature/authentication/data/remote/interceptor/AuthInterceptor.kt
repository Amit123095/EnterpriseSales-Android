package com.amit.enterprisesales.feature.authentication.data.remote.interceptor

import com.amit.enterprisesales.BuildConfig
import com.amit.enterprisesales.feature.authentication.data.local.AuthTokenStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.HttpUrl.Companion.toHttpUrl
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenStorage: AuthTokenStorage
) : Interceptor {

    private val apiHost = BuildConfig.BASE_URL.toHttpUrl().host

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()

        if (request.url.host != apiHost ||
            request.url.encodedPath.endsWith("/api/v1/auth/login")
        ) {
            return chain.proceed(request)
        }

        val storedToken = runBlocking(Dispatchers.IO) {
            tokenStorage.getToken()
        }

        val validToken = storedToken?.takeIf {
            it.expiresAtEpochMillis > System.currentTimeMillis()
        }

        if (storedToken != null && validToken == null) {
            runBlocking(Dispatchers.IO) {
                tokenStorage.clearToken()
            }
        }

        val authenticatedRequest = validToken?.let {
            request.newBuilder()
                .header("Authorization", "Bearer ${it.token}")
                .build()
        } ?: request

        return chain.proceed(authenticatedRequest)
    }
}
