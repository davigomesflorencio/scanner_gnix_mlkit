package com.davi.dev.scannermlkit.presentation.screens.signaturepad

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.domain.model.SignatureData
import com.davi.dev.scannermlkit.presentation.screens.viewModel.SignatureViewModel
import com.davi.dev.scannermlkit.presentation.theme.ScannermlkitTheme
import kotlin.math.min

@Composable
fun SignaturePadScreen(
    onSignatureConfirmed: (SignatureData) -> Unit,
    viewModel: SignatureViewModel = viewModel(),
) {
    val currentPath = viewModel.currentPath
    val selectedColor = viewModel.selectedPathColor
    val recentSignatures = viewModel.recentSignatures

    Column(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.sign_pdf),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(12.dp))

        ColorSelectionRow(selectedColor = selectedColor) { color ->
            viewModel.setSelectedColor(color)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier.fillMaxWidth().height(220.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.White, RoundedCornerShape(24.dp))
                    .pointerInput(Unit) {
                        // KEY CHANGED TO Unit
                        detectDragGestures(
                            onDragStart = { offset ->
                                viewModel.startNewPath(offset)
                            },
                            onDragEnd = { /* Optional: finalize path */ },
                            onDragCancel = { /* Optional: handle cancel */ },
                            onDrag = { change, _ ->
                                change.consume()
                                viewModel.addPointToPath(change.position)
                            },
                        )
                    },
            ) {
                // Set canvas size for ViewModel
                viewModel.setCanvasSize(size.width, size.height)

                val pathForDrawing = viewModel.currentSignatureData?.path ?: currentPath
                val colorForDrawing = viewModel.currentSignatureData?.color ?: selectedColor

                if (!pathForDrawing.isEmpty) {
                    withTransform(transformBlock = {
                        // Apply transformations if a saved signature is loaded
                        viewModel.currentSignatureData?.let { data ->
                            // Calculate scale to fit the original signature within the current canvas aspect ratio
                            val originalWidth = data.width
                            val originalHeight = data.height

                            if (originalWidth > 0 && originalHeight > 0) {
                                val scaleFactorX = size.width / originalWidth
                                val scaleFactorY = size.height / originalHeight
                                val overallScale = min(scaleFactorX, scaleFactorY) * data.scale

                                scale(overallScale, overallScale)

                                // Calculate translation to center the scaled path, considering original offset
                                val scaledOriginalWidth = originalWidth * overallScale
                                val scaledOriginalHeight = originalHeight * overallScale

                                val translateX = (size.width - scaledOriginalWidth) / 2 + data.offsetX * overallScale
                                val translateY = (size.height - scaledOriginalHeight) / 2 + data.offsetY * overallScale

                                translate(translateX, translateY)
                            }
                        }
                    }) {
                        drawPath(
                            path = pathForDrawing,
                            color = colorForDrawing,
                            style =
                            Stroke(
                                width = 8.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }
            }
            if (currentPath.isEmpty && viewModel.currentSignatureData == null) {
                Text(
                    text = stringResource(R.string.sign_here),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.Gray,
                )
            }
        }

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = { viewModel.clearSignature() },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.clear), maxLines = 1)
            }
            FilledTonalButton(
                onClick = {
                    // Pass current scale/offset from ViewModel if available, otherwise defaults
                    val currentData = viewModel.currentSignatureData
                    viewModel.saveSignature(
                        scale = currentData?.scale ?: 1f,
                        offsetX = currentData?.offsetX ?: 0f,
                        offsetY = currentData?.offsetY ?: 0f,
                    )
                },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.save), maxLines = 1)
            }
            Button(
                onClick = {
                    val finalSignature =
                        viewModel.currentSignatureData ?: SignatureData(
                            path = currentPath,
                            width = viewModel.canvasWidth,
                            height = viewModel.canvasHeight,
                            color = selectedColor,
                        )
                    onSignatureConfirmed(finalSignature)
                },
                enabled = !currentPath.isEmpty || viewModel.currentSignatureData != null,
                modifier = Modifier.weight(1.3f),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.confirm), maxLines = 1)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Recent signatures
        if (recentSignatures.isNotEmpty()) {
            Text(
                text = stringResource(R.string.recent_signatures),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(recentSignatures) { signature ->
                    SignaturePreview(signature = signature) { loadedSignature ->
                        viewModel.loadSignature(loadedSignature)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun ColorSelectionRow(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SignatureColors.forEach { color ->
            val selected = color == selectedColor
            Box(
                modifier =
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    ).clickable { onColorSelected(color) },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

// Ink colors that stay readable on the white page (no yellow).
private val SignatureColors =
    listOf(Color.Black, Color(0xFF1E40AF), Color(0xFFDC2626), Color(0xFF15803D), Color(0xFF7E22CE), Color(0xFFEA580C))

@Composable
fun SignaturePreview(
    signature: SignatureData,
    onClick: (SignatureData) -> Unit,
) {
    Box(
        modifier =
        Modifier
            .size(80.dp, 60.dp) // Fixed size for preview
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable { onClick(signature) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!signature.path.isEmpty) {
                withTransform(transformBlock = {
                    // Scale the signature path to fit within the preview box
                    val pathBounds = signature.path.getBounds()
                    if (pathBounds.width > 0 && pathBounds.height > 0) {
                        val scaleFactor = min(size.width / pathBounds.width, size.height / pathBounds.height)
                        val finalScale = scaleFactor * 0.1f // Fit with some padding

                        scale(finalScale, finalScale)

                        // Translate to center the path
                        translate(
                            (size.width - pathBounds.width * finalScale) / 2 - pathBounds.left * finalScale,
                            (size.height - pathBounds.height * finalScale) / 2 - pathBounds.top * finalScale,
                        )
                    }
                }) {
                    drawPath(
                        path = signature.path,
                        color = signature.color,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun PreviewSignaturePadScreen() {
    ScannermlkitTheme {
        SignaturePadScreen(onSignatureConfirmed = {})
    }
}
