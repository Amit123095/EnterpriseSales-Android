package com.amit.enterprisesales.feature.customer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.amit.enterprisesales.feature.customer.domain.model.CreateCustomer

@Composable
fun CreateCustomerScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onCreateCustomer: (CreateCustomer) -> Unit
) {
    var customerCode by remember { mutableStateOf("") }
    var companyName by remember { mutableStateOf("") }
    var contactPerson by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var postalCode by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Create Customer",
            style = MaterialTheme.typography.headlineSmall
        )

        OutlinedTextField(
            value = customerCode,
            onValueChange = { customerCode = it },
            label = { Text("Customer Code *") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = companyName,
            onValueChange = { companyName = it },
            label = { Text("Company Name *") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = contactPerson,
            onValueChange = { contactPerson = it },
            label = { Text("Contact Person *") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone *") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Address") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = city,
            onValueChange = { city = it },
            label = { Text("City") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = state,
            onValueChange = { state = it },
            label = { Text("State") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = country,
            onValueChange = { country = it },
            label = { Text("Country") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = postalCode,
            onValueChange = { postalCode = it },
            label = { Text("Postal Code") },
            modifier = Modifier.fillMaxWidth()
        )

        validationError?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = {
                validationError = when {
                    customerCode.isBlank() -> "Customer code is required."
                    companyName.isBlank() -> "Company name is required."
                    contactPerson.isBlank() -> "Contact person is required."
                    phone.isBlank() -> "Phone is required."
                    email.isNotBlank() &&
                            !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
                        "Enter a valid email address."
                    else -> null
                }

                if (validationError == null) {
                    onCreateCustomer(
                        CreateCustomer(
                            customerCode = customerCode.trim(),
                            companyName = companyName.trim(),
                            contactPerson = contactPerson.trim(),
                            email = email.trim().takeIf { it.isNotEmpty() },
                            phone = phone.trim(),
                            address = address.trim().takeIf { it.isNotEmpty() },
                            city = city.trim().takeIf { it.isNotEmpty() },
                            state = state.trim().takeIf { it.isNotEmpty() },
                            country = country.trim().takeIf { it.isNotEmpty() },
                            postalCode = postalCode.trim().takeIf { it.isNotEmpty() }
                        )
                    )
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoading) {
                CircularProgressIndicator()
            } else {
                Text("Create Customer")
            }
        }

        Button(
            onClick = onBack,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cancel")
        }
    }
}