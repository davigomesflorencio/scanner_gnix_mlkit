package com.davi.dev.scannermlkit.domain.model

/** Features with a free-use limit. The Premium plan (later steps) lifts it. */
enum class Feature(
    val freeUses: Int,
) {
    WATERMARK(2),
    SIGNATURE(2),
}
