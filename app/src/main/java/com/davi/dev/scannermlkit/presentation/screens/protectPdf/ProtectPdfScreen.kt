package com.davi.dev.scannermlkit.presentation.screens.protectPdf

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.presentation.components.CardIntroduction
import com.davi.dev.scannermlkit.presentation.components.PDFSimpleItem
import com.davi.dev.scannermlkit.presentation.components.PdfOperation
import com.davi.dev.scannermlkit.presentation.components.feedback.LocalFeedback
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.presentation.screens.viewModel.ProtectPdfViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProtectPdfScreen(
    protectPdfViewModel: ProtectPdfViewModel = viewModel(),
    onSuccess: () -> Unit = {},
) {
    val feedback = LocalFeedback.current
    val context = LocalContext.current
    val selectedPdfUri by protectPdfViewModel.selectedPdfUri.collectAsState()

    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordMatchError by remember { mutableStateOf(false) }

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                protectPdfViewModel.selectPdf(it)
            }
        }

    LaunchedEffect(Unit) {
        protectPdfViewModel.splitStatus.collect { message ->
            feedback.show(message.text, message.type)
            if (message.type == MessageType.Success) onSuccess()
        }
    }

    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CardIntroduction(
            operation = PdfOperation.PROTECT,
            title = stringResource(R.string.protect_pdf),
            description =
            stringResource(R.string.protect_pdf_description),
        )
        Button(
            onClick = { launcher.launch("application/pdf") },
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FileUpload, contentDescription = null)
                Text(text = stringResource(R.string.select_pdf_file), modifier = Modifier.padding(start = 8.dp))
            }
        }

        if (selectedPdfUri != null) {
            Spacer(Modifier.height(8.dp))

            PDFSimpleItem(selectedPdfUri!!)

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    passwordMatchError = false // Reset the error when the user types
                },
                label = { Text(stringResource(R.string.password)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.lock_icon)) },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    passwordMatchError = false // Reset the error when the user types
                },
                label = { Text(stringResource(R.string.confirm_password)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.lock_icon)) },
                modifier = Modifier.fillMaxWidth(),
                isError = passwordMatchError,
            )

            if (passwordMatchError) {
                Text(
                    text = stringResource(R.string.passwords_do_not_match),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                enabled = password == confirmPassword && password.isNotBlank(),
                onClick = {
                    if (password == confirmPassword && password.isNotBlank()) {
                        // Here you would call the logic to protect the PDF
                        // Example: onProtectClick(password)
                        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())

                        protectPdfViewModel.protectPdf("protect_$timestamp.pdf", password, confirmPassword)
                        passwordMatchError = false
                        // Clear the fields after success, if desired
                        // password = ""
                        // confirmPassword = ""
                    } else {
                        passwordMatchError = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.protect_pdf))
            }
        }
    }
}
