package com.davi.dev.scannermlkit.presentation.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.davi.dev.scannermlkit.domain.model.UseCheck

/** Sends the user where a blocked use needs to go: sign in with Google, or the limit screen. */
fun NavBackStack<NavKey>.handleBlocked(
    check: UseCheck,
    onOffline: () -> Unit,
) {
    when (check) {
        UseCheck.LOGIN_REQUIRED -> add(Routes.GoogleLoginRequired)
        UseCheck.LIMIT_REACHED -> add(Routes.Paywall(limitReached = true))
        UseCheck.OFFLINE -> onOffline()
        UseCheck.ALLOWED -> Unit
    }
}
