package com.amit.enterprisesales.feature.customer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun CustomerListScreen(
    onBack: () -> Unit,
    viewModel: CustomerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showCreateForm by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        viewModel.loadCustomers()
    }

    LaunchedEffect(uiState.isCreateSuccess) {
        if (uiState.isCreateSuccess) {
            showCreateForm = false
            viewModel.resetCreateSuccess()
            viewModel.loadCustomers()
        }
    }

    if (showCreateForm) {
        CreateCustomerScreen(
            isLoading = uiState.isLoading,
            errorMessage = uiState.errorMessage,
            onBack = {
                viewModel.clearError()
                showCreateForm = false
            },
            onCreateCustomer = viewModel::createCustomer
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Customer Management",
                style = MaterialTheme.typography.headlineSmall
            )

            Button(onClick = onBack) {
                Text("Back to Dashboard")
            }

            Button(
                onClick = {
                    viewModel.resetCreateSuccess()
                    viewModel.clearError()
                    showCreateForm = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Create Customer")
            }

            // Show loading indicator without hiding existing customers.
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            // Display errors while preserving any previously loaded data.
            uiState.errorMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error
                )

                Button(
                    onClick = viewModel::loadCustomers
                ) {
                    Text("Retry")
                }
            }

            when {
                uiState.customers.isNotEmpty() -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = uiState.customers,
                            key = { customer -> customer.id }
                        ) { customer ->
                            Card(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = customer.companyName,
                                        style = MaterialTheme.typography.titleMedium
                                    )

                                    Text("Code: ${customer.customerCode}")
                                    Text("Contact: ${customer.contactPerson}")
                                    Text("Phone: ${customer.phone}")

                                    customer.email?.let { email ->
                                        Text("Email: $email")
                                    }
                                }
                            }
                        }
                    }
                }

                !uiState.isLoading && uiState.errorMessage == null -> {
                    Text("No customers found.")
                }
            }
        }
    }
}
