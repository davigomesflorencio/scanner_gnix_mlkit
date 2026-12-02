package com.davi.dev.scannermlkit.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import com.davi.dev.scannermlkit.R

val provider =
    GoogleFont.Provider(
        providerAuthority = "com.google.android.gms.fonts",
        providerPackage = "com.google.android.gms",
        certificates = R.array.com_google_android_gms_fonts_certs,
    )

val interFontFamily =
    FontFamily(
        Font(
            googleFont = GoogleFont("Inter"),
            fontProvider = provider,
        ),
    )

// Default Material 3 typography values
val baseline = Typography()

val AppTypography =
    Typography(
        displayLarge = baseline.displayLarge.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Bold),
        displayMedium = baseline.displayMedium.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Bold),
        displaySmall = baseline.displaySmall.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Bold),
        headlineLarge = baseline.headlineLarge.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Medium),
        headlineMedium = baseline.headlineMedium.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Medium),
        headlineSmall = baseline.headlineSmall.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Medium),
        titleLarge = baseline.titleLarge.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Bold),
        titleMedium = baseline.titleMedium.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Bold),
        titleSmall = baseline.titleSmall.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Bold),
        bodyLarge = baseline.bodyLarge.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Normal),
        bodyMedium = baseline.bodyMedium.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Normal),
        bodySmall = baseline.bodySmall.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Normal),
        labelLarge = baseline.labelLarge.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Normal),
        labelMedium = baseline.labelMedium.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Normal),
        labelSmall = baseline.labelSmall.copy(fontFamily = interFontFamily, fontWeight = FontWeight.Normal),
    )
