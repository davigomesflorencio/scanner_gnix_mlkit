package com.davi.dev.scannermlkit.presentation.screens.allPdf

import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.model.SignatureData
import com.davi.dev.scannermlkit.domain.model.UseCheck
import com.davi.dev.scannermlkit.domain.pdf.PdfBoxManager
import com.davi.dev.scannermlkit.domain.pdf.PdfManager
import com.davi.dev.scannermlkit.domain.pdf.PdfSaveResult
import com.davi.dev.scannermlkit.presentation.components.CustomCircularProgress
import com.davi.dev.scannermlkit.presentation.components.ExpandableFabGroup
import com.davi.dev.scannermlkit.presentation.components.feedback.LocalFeedback
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.presentation.navigation.Routes
import com.davi.dev.scannermlkit.presentation.navigation.handleBlocked
import com.davi.dev.scannermlkit.presentation.screens.signaturepad.SignaturePadScreen
import com.davi.dev.scannermlkit.presentation.screens.viewModel.UsageViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NativePdfViewer(
    uri: Uri,
    navBackStack: NavBackStack<NavKey>,
    usageViewModel: UsageViewModel = viewModel(),
) {
    val feedback = LocalFeedback.current
    val resources = LocalResources.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var currentUri by remember { mutableStateOf<Uri?>(null) }
    var isEncrypted by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var isCheckingEncryption by remember { mutableStateOf(true) }

    LaunchedEffect(uri) {
        withContext(Dispatchers.IO) {
            val isLocked =
                try {
                    context.contentResolver.openInputStream(uri)?.use {
                        PdfManager.isPdfEncrypted(it)
                    } ?: false
                } catch (_: Exception) {
                    false
                }

            if (isLocked) {
                isEncrypted = true
                showPasswordDialog = true
            } else {
                currentUri = uri
            }
            isCheckingEncryption = false
        }
    }

    val rendererResource =
        remember(currentUri) {
            currentUri?.let {
                try {
                    val pfd = context.contentResolver.openFileDescriptor(it, "r")
                    pfd?.let { fd -> PdfRenderer(fd) }
                } catch (_: Exception) {
                    null
                }
            }
        }

    var maxWidthDp by remember { mutableStateOf(0.dp) }

    DisposableEffect(rendererResource) {
        onDispose {
            rendererResource?.close()
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showBottomSheet by remember { mutableStateOf(false) }
    var currentPageIndex by remember { mutableIntStateOf(0) }

    val signaturesOnPage = remember { mutableStateMapOf<Int, List<SignatureData>>() }

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { /* Block dismiss if desired */ },
            title = { Text(text = stringResource(R.string.protected_pdf)) },
            text = {
                Column {
                    Text(text = stringResource(R.string.password_required_to_be_opened))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.password)) },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch(Dispatchers.IO) {
                        val tempFile = File(context.cacheDir, "decrypted_temp.pdf")
                        val success =
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                FileOutputStream(tempFile).use { output ->
                                    PdfManager.decryptPdf(input, output, password)
                                }
                            } ?: false

                        if (success) {
                            withContext(Dispatchers.Main) {
                                currentUri = Uri.fromFile(tempFile)
                                showPasswordDialog = false
                            }
                        } else {
                            withContext(Dispatchers.Main) {
                                feedback.show(resources.getString(R.string.incorrect_password), MessageType.Error)
                            }
                        }
                    }
                }) {
                    Text(stringResource(R.string.open))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    Scaffold(
        floatingActionButton = {
            if (rendererResource != null) {
                ExpandableFabGroup(
                    expand = signaturesOnPage.values.any { it.isNotEmpty() },
                    action1 = {
                        scope.launch(Dispatchers.IO) {
                            val firstPageSignatures = signaturesOnPage[0] ?: emptyList()
                            if (firstPageSignatures.isEmpty()) {
                                withContext(Dispatchers.Main) {
                                    feedback.show(resources.getString(R.string.no_signature_first_page), MessageType.Info)
                                }
                                return@launch
                            }

                            val check = usageViewModel.check(Feature.SIGNATURE)
                            if (check != UseCheck.ALLOWED) {
                                withContext(Dispatchers.Main) {
                                    navBackStack.handleBlocked(check) {
                                        feedback.show(resources.getString(R.string.usage_check_offline), MessageType.Error)
                                    }
                                }
                                return@launch
                            }

                            val uriToProcess = currentUri ?: return@launch
                            val originalFile = File(context.cacheDir, "original_temp_${System.currentTimeMillis()}.pdf")

                            try {
                                context.contentResolver.openInputStream(uriToProcess)?.use { input ->
                                    FileOutputStream(originalFile).use { output ->
                                        input.copyTo(output)
                                    }
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) {
                                    feedback.show(resources.getString(R.string.error_preparing_file, e.message), MessageType.Error)
                                }
                                return@launch
                            }

                            val renderer = rendererResource ?: return@launch
                            val page = renderer.openPage(0)
                            val pdfW = page.width.toFloat()
                            val pdfH = page.height.toFloat()
                            page.close()

                            val viewSize =
                                with(density) {
                                    val maxWidthPxValue = maxWidthDp.toPx()
                                    val displayedHeightPx = maxWidthPxValue * (pdfH / pdfW)
                                    Size(maxWidthPxValue, displayedHeightPx)
                                }

                            val result =
                                PdfBoxManager.saveWithPdfBox(
                                    context = context,
                                    originalFile = originalFile,
                                    paths = firstPageSignatures,
                                    viewSize = viewSize,
                                )

                            if (result is PdfSaveResult.Success) usageViewModel.registerUse(Feature.SIGNATURE)

                            withContext(Dispatchers.Main) {
                                when (result) {
                                    is PdfSaveResult.Success -> {
                                        feedback.show(resources.getString(R.string.saved_successfully), MessageType.Success)
                                        navBackStack.clear()
                                        navBackStack.add(Routes.Home)
                                    }

                                    is PdfSaveResult.Error -> {
                                        feedback.show(resources.getString(R.string.error_saving, result.message), MessageType.Error)
                                    }
                                }
                            }
                        }
                    },
                    action2 = { showBottomSheet = true },
                )
            }
        },
    ) { padding ->
        BoxWithConstraints(
            modifier =
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            maxWidthDp = maxWidth
            val maxHeightDp = maxHeight

            if (isCheckingEncryption) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CustomCircularProgress()
                }
            } else if (rendererResource != null) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    items(rendererResource.pageCount) { pageIdx ->
                        val pageSignatures = signaturesOnPage.getOrDefault(pageIdx, emptyList())
                        PDFPage(
                            renderer = rendererResource,
                            pageIndex = pageIdx,
                            signatures = pageSignatures,
                            onPageScrolled = { currentPageIndex = it },
                            parentMaxWidthDp = maxWidthDp,
                            parentMaxHeightDp = maxHeightDp,
                            onDeleteSignature = { signatureToDelete ->
                                val currentList = signaturesOnPage[pageIdx] ?: emptyList()
                                signaturesOnPage[pageIdx] = currentList.filter { it != signatureToDelete }
                            },
                            onUpdateSignature = { updatedSignature ->
                                val currentList = signaturesOnPage[pageIdx] ?: emptyList()
                                signaturesOnPage[pageIdx] =
                                    currentList.map {
                                        if (it.path == updatedSignature.path) updatedSignature else it
                                    }
                            },
                        )
                    }
                    item {
                        Spacer(Modifier.height(100.dp))
                    }
                }
                Box(
                    modifier = Modifier.align(Alignment.BottomStart),
                    contentAlignment = Alignment.Center,
                ) {
                    Card(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "${currentPageIndex + 1} / ${rendererResource.pageCount}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            } else if (!isEncrypted || !showPasswordDialog) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (isEncrypted) {
                        Text(stringResource(R.string.pdf_protected_by_password))
                    } else {
                        CustomCircularProgress()
                    }
                }
            }

            if (showBottomSheet) {
                ModalBottomSheet(
                    onDismissRequest = {
                        scope.launch {
                            sheetState.hide()
                            showBottomSheet = false
                        }
                    }, // Ensure dismiss also hides it
                    sheetState = sheetState,
                ) {
                    SignaturePadScreen(
                        onSignatureConfirmed = { signatureData ->
                            val pageIndex = currentPageIndex
                            val currentList = signaturesOnPage[pageIndex] ?: emptyList()
                            signaturesOnPage[pageIndex] = currentList + signatureData

                            scope.launch {
                                sheetState.hide()
                                showBottomSheet = false
                            }
                        },
                    )
                }
            }
        }
    }
}
