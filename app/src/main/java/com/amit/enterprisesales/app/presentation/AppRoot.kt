package com.amit.enterprisesales.app.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amit.enterprisesales.feature.authentication.presentation.LoginScreen
import com.amit.enterprisesales.feature.customer.presentation.CustomerListScreen

@Composable
fun AppRoot() {
    val context = LocalContext.current

    val permissionRequired = Build.VERSION.SDK_INT >= 37

    var hasLocalNetworkPermission by remember {
        mutableStateOf(
            !permissionRequired ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_LOCAL_NETWORK
                    ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocalNetworkPermission = granted
    }

    if (hasLocalNetworkPermission) {
        AppContent()
    } else {
        LocalNetworkPermissionScreen(
            onRequestPermission = {
                permissionLauncher.launch(
                    Manifest.permission.ACCESS_LOCAL_NETWORK
                )
            }
        )
    }
}

@Composable
private fun LocalNetworkPermissionScreen(
    onRequestPermission: () -> Unit
) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Local network access required",
                style = MaterialTheme.typography.headlineSmall
            )

            Text(
                text = "EnterpriseSales needs local network access " +
                        "to connect to its backend for sign-in and data synchronization.",
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyMedium
            )

            Button(
                onClick = onRequestPermission,
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Text("Allow local network access")
            }
        }
    }
}

@Composable
private fun AppContent() {
    val viewModel: AppViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showCustomers by remember {
        mutableStateOf(false)
    }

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
                if (showCustomers) {
                    CustomerListScreen(
                        onBack = {
                            showCustomers = false
                        }
                    )
                } else {
                    DashboardScreen(
                        session = state.session,
                        modifier = Modifier.padding(innerPadding),
                        onOpenCustomers = {
                            showCustomers = true
                        },
                        onLogout = {
                            showCustomers = false
                            viewModel.logout()
                        }
                    )
                }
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
