package com.davi.dev.scannermlkit.presentation.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

/**
 * Switches between the top-level tabs without stacking repeated entries:
 * the stack is always `[Home]` or `[Home, route]`, so Back from a tab returns to Home and Back from Home leaves the app.
 */
fun NavBackStack<NavKey>.navigateToTopLevel(route: NavKey) {
    if (lastOrNull() == route) return
    clear()
    add(Routes.Home)
    if (route != Routes.Home) add(route)
}
