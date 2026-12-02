package com.davi.dev.scannermlkit.domain.enums

enum class CompressionLevel(
    val level: Int,
    val label: String,
) {
    LOW(3, "Low"),
    MEDIUM(6, "Medium"),
    HIGH(9, "High"),
}
