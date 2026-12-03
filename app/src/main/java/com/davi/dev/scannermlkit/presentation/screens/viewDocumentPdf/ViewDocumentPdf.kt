package com.davi.dev.scannermlkit.presentation.screens.viewDocumentPdf

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.presentation.components.sharePdf
import com.davi.dev.scannermlkit.presentation.theme.ScannermlkitTheme
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewDocumentPdf(
    filePath: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val file = File(filePath)

    val composition by rememberLottieComposition(
        LottieCompositionSpec.Asset("no_history.json"),
    )

    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = LottieConstants.IterateForever,
    )

    // The app bar is hidden for this route, and the parent Scaffold already pads the system bars, so no insets here.
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = { Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            if (file.exists()) {
                FloatingActionButton(onClick = { context.sharePdf(file, resources.getString(R.string.export_pdf)) }) {
                    Icon(Icons.Default.Share, contentDescription = stringResource(R.string.share_doc))
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (file.exists()) {
                val uri: Uri =
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.provider", // Deve ser igual ao 'authorities' no Manifest
                        file,
                    )
                ViewPage(uri)
            } else {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LottieAnimation(
                        composition = composition,
                        progress = { progress },
                    )
                    Spacer(Modifier.height(26.dp))
                    Text(
                        stringResource(R.string.file_not_found),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun PreviewViewDocumentPdf() {
    ScannermlkitTheme {
        ViewDocumentPdf("filePath", onBack = {})
    }
}
