package com.davi.dev.scannermlkit.presentation.screens.splitPdf

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.presentation.components.CardIntroduction
import com.davi.dev.scannermlkit.presentation.components.CustomDivider
import com.davi.dev.scannermlkit.presentation.components.PDFSimpleItem
import com.davi.dev.scannermlkit.presentation.components.PdfOperation
import com.davi.dev.scannermlkit.presentation.components.feedback.LocalFeedback
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.presentation.screens.viewModel.SplitPdfViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SplitPdfScreen(
    viewModel: SplitPdfViewModel,
    onSuccess: () -> Unit = {},
) {
    val feedback = LocalFeedback.current
    val resources = LocalResources.current
    val context = LocalContext.current
    val selectedPdfUri by viewModel.selectedPdfUri.collectAsState()
    val pageCount by viewModel.pageCount.collectAsState()

    val fileNameState = rememberTextFieldState("")
    var startPage by remember { mutableStateOf("1") }
    var endPage by remember { mutableStateOf("") }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            viewModel.selectPdf(it)
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            fileNameState.edit {
                replace(0, length, "split_$timestamp")
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.splitStatus.collect { message ->
            feedback.show(message.text, message.type)
            if (message.type == MessageType.Success) onSuccess()
        }
    }

    LaunchedEffect(pageCount) {
        if (pageCount > 0) {
            endPage = pageCount.toString()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CardIntroduction(
                operation = PdfOperation.SPLIT,
                title = stringResource(R.string.split_pdf),
                description = stringResource(R.string.split_description),
            )

            Button(
                onClick = { launcher.launch("application/pdf") },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FileUpload, contentDescription = null)
                    Text(text = stringResource(R.string.select_pdf_file), modifier = Modifier.padding(start = 8.dp))
                }
            }

            if (selectedPdfUri != null) {
                PDFSimpleItem(selectedPdfUri!!)

                CustomDivider()

                Text(
                    stringResource(R.string.settings),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                )

                Text(
                    stringResource(R.string.file_name),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )

                TextField(
                    state = fileNameState,
                    label = { Text(stringResource(R.string.file_name)) },
                    lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 2),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    stringResource(R.string.page_range_total, pageCount),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    OutlinedTextField(
                        value = startPage,
                        onValueChange = { if (it.all { char -> char.isDigit() }) startPage = it },
                        label = { Text(stringResource(R.string.start)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endPage,
                        onValueChange = { if (it.all { char -> char.isDigit() }) endPage = it },
                        label = { Text(stringResource(R.string.end)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (selectedPdfUri != null) {
            Button(
                onClick = {
                    val start = startPage.toIntOrNull() ?: 1
                    val end = endPage.toIntOrNull() ?: pageCount
                    val fileName = fileNameState.text.toString()

                    if (start < 1 || end > pageCount || start > end) {
                        feedback.show(resources.getString(R.string.invalid_page_range, pageCount), MessageType.Info)
                    } else if (fileName.isBlank()) {
                        feedback.show(resources.getString(R.string.enter_name_for_file), MessageType.Info)
                    } else {
                        viewModel.splitPdf(fileName, start, end)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
            ) {
                Text(
                    stringResource(R.string.split_file),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }
}
