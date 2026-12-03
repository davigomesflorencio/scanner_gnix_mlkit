package com.davi.dev.scannermlkit.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

object Routes {
    @Serializable
    data object Splash : NavKey

    @Serializable
    data object Welcome : NavKey

    @Serializable
    data object SignIn : NavKey

    @Serializable
    data object SignUp : NavKey

    @Serializable
    data object Home : NavKey

    @Serializable
    data object History : NavKey

    @Serializable
    data object SignPDF : NavKey

    @Serializable
    data object ScanDocument : NavKey

    @Serializable
    data object ScanQrCode : NavKey

    @Serializable
    data object SelectViewDocument : NavKey

    @Serializable
    data class ViewDocument(
        val filePath: String,
    ) : NavKey

    @Serializable
    data object MergePdf : NavKey

    @Serializable
    data object SplitPdf : NavKey

    @Serializable
    data object ProtectPdf : NavKey

    @Serializable
    data object CompressPdf : NavKey

    @Serializable
    data object WatermarkPdf : NavKey

    @Serializable
    data object Account : NavKey

    @Serializable
    data class Paywall(
        /** True when a blocked free use opened it, false when the user asked for Premium. */
        val limitReached: Boolean = false,
    ) : NavKey

    @Serializable
    data object GoogleLoginRequired : NavKey

    @Serializable
    data object PrivacyPolicyTerms : NavKey
}
