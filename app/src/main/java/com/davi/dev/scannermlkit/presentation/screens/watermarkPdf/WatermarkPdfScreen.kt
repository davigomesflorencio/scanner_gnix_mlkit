package com.davi.dev.scannermlkit.presentation.screens.watermarkPdf

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TextSnippet
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.domain.model.UseCheck
import com.davi.dev.scannermlkit.domain.repository.UNLIMITED_USES
import com.davi.dev.scannermlkit.presentation.components.CardIntroduction
import com.davi.dev.scannermlkit.presentation.components.PDFSimpleItem
import com.davi.dev.scannermlkit.presentation.components.PdfOperation
import com.davi.dev.scannermlkit.presentation.components.feedback.LocalFeedback
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.presentation.screens.viewModel.WatermarkPdfViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatermarkPdfScreen(
    watermarkPdfViewModel: WatermarkPdfViewModel = viewModel(),
    onSuccess: () -> Unit = {},
    onBlocked: (UseCheck) -> Unit = {},
) {
    val feedback = LocalFeedback.current
    val context = LocalContext.current
    val selectedPdfUri by watermarkPdfViewModel.pdfFileUri.collectAsState()
    val remainingUses by watermarkPdfViewModel.remainingUses.collectAsState(initial = null)

    var watermarkText by remember { mutableStateOf("") }
    var tiled by remember { mutableStateOf(true) }

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                watermarkPdfViewModel.setFileUri(it)
            }
        }

    LaunchedEffect(Unit) {
        watermarkPdfViewModel.watermarkStatus.collect { message ->
            feedback.show(message.text, message.type)
            if (message.type == MessageType.Success) onSuccess()
        }
    }

    LaunchedEffect(Unit) {
        watermarkPdfViewModel.blocked.collect { onBlocked(it) }
    }

    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CardIntroduction(
            operation = PdfOperation.WATERMARK,
            title = stringResource(R.string.watermark_pdf),
            description = stringResource(R.string.watermark_description),
        )

        remainingUses?.takeIf { it != UNLIMITED_USES }?.let {
            Text(
                text = pluralStringResource(R.plurals.free_uses_left, it, it),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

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
                value = watermarkText,
                onValueChange = { watermarkText = it },
                label = { Text(stringResource(R.string.watermark_text)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Default.TextSnippet, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.watermark_repeat), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = tiled, onCheckedChange = { tiled = it })
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                enabled = watermarkText.isNotBlank(),
                onClick = {
                    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                    watermarkPdfViewModel.addWatermark(watermarkText, "watermarked_$timestamp", tiled)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.add_watermark))
            }
        }
    }
}
