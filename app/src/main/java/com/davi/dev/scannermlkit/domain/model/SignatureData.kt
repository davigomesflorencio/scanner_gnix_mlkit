package com.davi.dev.scannermlkit.domain.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

// Data class to hold signature information with transformations
data class SignatureData(
    val path: Path,
    // Original width of the path
    val width: Float,
    // Original height of the path
    val height: Float,
    // User-applied scale
    val scale: Float = 1f,
    // User-applied offset X
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    // Default color for the signature path
    val color: Color = Color.Black,
)
