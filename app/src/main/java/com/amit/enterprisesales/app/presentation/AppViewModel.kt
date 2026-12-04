package com.amit.enterprisesales.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amit.enterprisesales.feature.authentication.domain.model.AuthSession
import com.amit.enterprisesales.feature.authentication.domain.model.SessionRestoreResult
import com.amit.enterprisesales.feature.authentication.domain.usecase.LogoutUseCase
import com.amit.enterprisesales.feature.authentication.domain.usecase.RestoreSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class AppViewModel @Inject constructor(
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<AppUiState>(
        AppUiState.CheckingSession
    )
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            verifySavedSession()
        }
    }

    fun restoreSession() {
        if (_uiState.value is AppUiState.CheckingSession) return

        viewModelScope.launch {
            _uiState.value = AppUiState.CheckingSession
            verifySavedSession()
        }
    }

    private suspend fun verifySavedSession() {
        try {
            _uiState.value = when (val result = restoreSessionUseCase()) {
                is SessionRestoreResult.Success ->
                    AppUiState.Authenticated(result.session)

                SessionRestoreResult.NoSession ->
                    AppUiState.Unauthenticated

                is SessionRestoreResult.SessionExpired ->
                    AppUiState.Unauthenticated

                is SessionRestoreResult.RetryableFailure ->
                    AppUiState.SessionVerificationFailed(result.message)
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            _uiState.value = AppUiState.SessionVerificationFailed(
                "Unable to verify your session. Please try again."
            )
        }
    }

    fun onLoginSuccess(session: AuthSession) {
        _uiState.value = AppUiState.Authenticated(session)
    }

    fun logout() {
        viewModelScope.launch {
            try {
                logoutUseCase()
                _uiState.value = AppUiState.Unauthenticated
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = AppUiState.SessionVerificationFailed(
                    "Unable to log out. Please try again."
                )
            }
        }
    }
}
