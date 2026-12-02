package com.davi.dev.scannermlkit.presentation.screens.scannerDocument

import android.content.Intent
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.presentation.components.feedback.LocalFeedback
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.presentation.screens.allPdf.PDFPage
import com.davi.dev.scannermlkit.presentation.screens.viewModel.ScannerDocumentViewModel

@Composable
fun ScannerDocument(viewModel: ScannerDocumentViewModel) {
    val feedback = LocalFeedback.current
    val resources = LocalResources.current
    val context = LocalContext.current
    val pdfFile by viewModel.pdfFile.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val rendererResource =
        remember(pdfFile) {
            if (pdfFile == null) return@remember null
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)?.let { pfd ->
                PdfRenderer(pfd)
            }
        }

    DisposableEffect(rendererResource) {
        onDispose {
            rendererResource?.close()
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let { message ->
            feedback.show(message, MessageType.Error)
            viewModel.clearErrorMessage()
        }
    }

    val file = pdfFile
    if (file == null) {
        NotInityScan()
    } else {
        LazyColumn(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 120.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.scan_finalized),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            file.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            if (rendererResource != null) {
                items(rendererResource.pageCount) { pageIdx ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        BoxWithConstraints {
                            PDFPage(
                                renderer = rendererResource,
                                pageIndex = pageIdx,
                                signatures = emptyList(),
                                onPageScrolled = { },
                                parentMaxWidthDp = maxWidth,
                                parentMaxHeightDp = maxHeight,
                                onDeleteSignature = { },
                            )
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        val authority = "${context.packageName}.provider"
                        val pdfUri = FileProvider.getUriForFile(context, authority, file)
                        val shareIntent =
                            Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_STREAM, pdfUri)
                                type = "application/pdf"
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                        context.startActivity(Intent.createChooser(shareIntent, resources.getString(R.string.export_pdf)))
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(text = stringResource(R.string.export_pdf))
                }
            }
        }
    }
}

@Composable
fun NotInityScan() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp).padding(bottom = 80.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 8.dp,
        ) {
            Image(
                painterResource(R.drawable.screenshoot2),
                contentScale = ContentScale.Fit,
                contentDescription = stringResource(R.string.preview_app),
                modifier = Modifier.height(340.dp),
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(
            stringResource(R.string.scan_all_documents),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.edit_scan_results),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
