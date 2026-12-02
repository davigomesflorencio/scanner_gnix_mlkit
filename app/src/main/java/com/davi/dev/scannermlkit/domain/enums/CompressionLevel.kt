package com.davi.dev.scannermlkit.domain.enums

import androidx.annotation.StringRes
import com.davi.dev.scannermlkit.R

enum class CompressionLevel(
    val level: Int,
    @StringRes val label: Int,
) {
    LOW(3, R.string.compression_low),
    MEDIUM(6, R.string.compression_medium),
    HIGH(9, R.string.compression_high),
}
