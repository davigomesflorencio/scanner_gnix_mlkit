package com.davi.dev.scannermlkit.presentation.navigation

import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import com.davi.dev.scannermlkit.R

enum class Destination(
    val route: NavKey,
    @StringRes val label: Int,
    val icon: Int,
    @StringRes val contentDescription: Int,
) {
    DOCUMENTS(Routes.Home, R.string.nav_home, R.drawable.ic_house, R.string.nav_home),
    SCANNER(Routes.ScanDocument, R.string.nav_scanner, R.drawable.ic_scan_pdf, R.string.nav_scanner),
    ACCOUNT(Routes.Account, R.string.nav_account, R.drawable.ic_user_round_cog, R.string.nav_account),
}
