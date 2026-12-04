package com.amit.enterprisesales.app.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amit.enterprisesales.feature.authentication.presentation.LoginScreen

@Composable
fun AppRoot(
    viewModel: AppViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->

        when (val state = uiState) {

            AppUiState.CheckingSession -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            AppUiState.Unauthenticated -> {
                LoginScreen(
                    modifier = Modifier.padding(innerPadding),
                    onLoginSuccess = viewModel::onLoginSuccess
                )
            }

            is AppUiState.Authenticated -> {
                DashboardScreen(
                    session = state.session,
                    modifier = Modifier.padding(innerPadding),
                    onLogout = viewModel::logout
                )
            }

            is AppUiState.SessionVerificationFailed -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Session verification failed",
                        style = MaterialTheme.typography.headlineSmall
                    )

                    Text(
                        text = state.message,
                        modifier = Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Button(
                        onClick = viewModel::restoreSession,
                        modifier = Modifier.padding(top = 20.dp)
                    ) {
                        Text("Retry")
                    }
                }
            }
        }
    }
}
