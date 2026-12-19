package com.davi.dev.scannermlkit.domain.repository

import androidx.annotation.StringRes
import com.davi.dev.scannermlkit.R

enum class AppLanguage(
    val tag: String,
    @StringRes val labelRes: Int,
) {
    SYSTEM("", R.string.language_system),
    ENGLISH("en", R.string.language_english),
    SPANISH("es", R.string.language_spanish),
    PORTUGUESE("pt", R.string.language_portuguese),
    ;

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            val normalized = tag?.lowercase()?.substringBefore('-')
            return entries.firstOrNull { it.tag.isNotEmpty() && it.tag == normalized } ?: SYSTEM
        }
    }
}

interface AppLocaleManager {
    fun getCurrentLanguage(): AppLanguage

    fun setLanguage(language: AppLanguage)
}
