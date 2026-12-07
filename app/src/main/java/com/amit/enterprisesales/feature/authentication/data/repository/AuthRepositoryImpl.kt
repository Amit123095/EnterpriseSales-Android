package com.amit.enterprisesales.feature.authentication.data.repository

import android.util.Log
import com.amit.enterprisesales.feature.authentication.data.local.AuthTokenStorage
import com.amit.enterprisesales.feature.authentication.data.remote.datasource.AuthRemoteDataSource
import com.amit.enterprisesales.feature.authentication.data.remote.dto.LoginRequestDto
import com.amit.enterprisesales.feature.authentication.data.remote.dto.LogoutRequestDto
import com.amit.enterprisesales.feature.authentication.domain.model.AuthResult
import com.amit.enterprisesales.feature.authentication.domain.model.AuthSession
import com.amit.enterprisesales.feature.authentication.domain.model.AuthUser
import com.amit.enterprisesales.feature.authentication.domain.model.SessionRestoreResult
import com.amit.enterprisesales.feature.authentication.domain.repository.AuthRepository
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class AuthRepositoryImpl @Inject constructor(
    private val remoteDataSource: AuthRemoteDataSource,
    private val tokenStorage: AuthTokenStorage
) : AuthRepository {

    companion object {
        private const val TAG = "AuthRepository"
    }

    override suspend fun login(
        email: String,
        password: String
    ): AuthResult {

        var failureStage = "Remote login request"

        return try {
            val response = remoteDataSource.login(
                LoginRequestDto(
                    email = email,
                    password = password
                )
            )

            val currentTimeMillis = System.currentTimeMillis()

            val expiresAtEpochMillis =
                currentTimeMillis + (response.expiresIn * 1000L)

            val refreshExpiresAtEpochMillis =
                currentTimeMillis + (response.refreshExpiresIn * 1000L)

            failureStage = "Secure token storage"

            tokenStorage.saveToken(
                token = response.accessToken,
                expiresAtEpochMillis = expiresAtEpochMillis,
                refreshToken = response.refreshToken,
                refreshExpiresAtEpochMillis = refreshExpiresAtEpochMillis,
                sessionId = response.sessionId
            )

            AuthResult.Success(
                session = AuthSession(
                    accessToken = response.accessToken,
                    user = AuthUser(
                        id = response.userId,
                        name = response.fullName,
                        email = response.email,
                        role = response.role
                    )
                )
            )

        } catch (exception: HttpException) {

            Log.e(
                TAG,
                "HTTP error during login. Code: ${exception.code()}",
                exception
            )

            val message = when (exception.code()) {
                400 -> "Please check your login details"
                401 -> "Invalid email or password"
                403 -> "Access denied"
                404 -> "Authentication service not found"
                in 500..599 -> "Server temporarily unavailable"
                else -> "Login failed. Please try again."
            }

            AuthResult.Failure(message)

        } catch (exception: CancellationException) {
            throw exception

        } catch (exception: IOException) {

            Log.e(
                TAG,
                "Login failed during: $failureStage",
                exception
            )

            AuthResult.Failure(
                "Unable to connect to the server. Check your internet connection."
            )

        } catch (exception: Exception) {

            Log.e(
                TAG,
                "Unexpected login failure during: $failureStage",
                exception
            )

            AuthResult.Failure(
                "Something went wrong. Please try again."
            )
        }
    }

    override suspend fun restoreSession(): SessionRestoreResult {

        var failureStage = "Reading stored token"

        return try {
            val storedToken = tokenStorage.getToken()
                ?: return SessionRestoreResult.NoSession

            if (
                storedToken.refreshExpiresAtEpochMillis <=
                System.currentTimeMillis()
            ) {
                tokenStorage.clearToken()

                return SessionRestoreResult.SessionExpired(
                    "Your session has expired. Please log in again."
                )
            }

            failureStage = "Verifying session with backend"

            val currentUser = remoteDataSource.getCurrentUser()

            // The Authenticator may have refreshed the access token.
            val latestToken = tokenStorage.getToken()
                ?: return SessionRestoreResult.SessionExpired(
                    "Your session is no longer valid. Please log in again."
                )

            SessionRestoreResult.Success(
                session = AuthSession(
                    accessToken = latestToken.token,
                    user = AuthUser(
                        id = currentUser.userId,
                        name = currentUser.fullName,
                        email = currentUser.email,
                        role = currentUser.role
                    )
                )
            )

        } catch (exception: HttpException) {

            Log.e(
                TAG,
                "HTTP error during session restoration. Code: ${exception.code()}",
                exception
            )

            when (exception.code()) {
                401, 403 -> {
                    tokenStorage.clearToken()

                    SessionRestoreResult.SessionExpired(
                        "Your session is no longer valid. Please log in again."
                    )
                }

                else -> {
                    SessionRestoreResult.RetryableFailure(
                        "Unable to verify your session. Please try again."
                    )
                }
            }

        } catch (exception: CancellationException) {
            throw exception

        } catch (exception: IOException) {

            Log.e(
                TAG,
                "Session restoration failed during: $failureStage",
                exception
            )

            SessionRestoreResult.RetryableFailure(
                "Unable to connect to the server. Please check your internet connection."
            )

        } catch (exception: Exception) {

            Log.e(
                TAG,
                "Unexpected session restoration failure during: $failureStage",
                exception
            )

            SessionRestoreResult.RetryableFailure(
                "Unable to restore your session. Please try again."
            )
        }
    }

    override suspend fun logout() {
        try {
            val storedToken = tokenStorage.getToken()

            if (storedToken != null) {
                remoteDataSource.logout(
                    LogoutRequestDto(
                        sessionId = storedToken.sessionId
                    )
                )
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.w(
                TAG,
                "Server logout failed. Clearing local session.",
                exception
            )
        } finally {
            withContext(NonCancellable) {
                tokenStorage.clearToken()
            }
        }
    }
}
