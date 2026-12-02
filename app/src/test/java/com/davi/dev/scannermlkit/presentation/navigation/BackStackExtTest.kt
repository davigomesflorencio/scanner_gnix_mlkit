package com.davi.dev.scannermlkit.presentation.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

class BackStackExtTest {
    private fun stack(vararg keys: NavKey) = NavBackStack<NavKey>(*keys)

    @Test
    fun tappingTheActiveTabDoesNothing() {
        val s = stack(Routes.Home, Routes.History)
        s.navigateToTopLevel(Routes.History)
        assertEquals(listOf<NavKey>(Routes.Home, Routes.History), s.toList())
    }

    @Test
    fun switchingTabsRebuildsTheStackAsHomePlusTab() {
        val s = stack(Routes.Home)
        s.navigateToTopLevel(Routes.History)
        s.navigateToTopLevel(Routes.Account)
        s.navigateToTopLevel(Routes.History)
        assertEquals(listOf<NavKey>(Routes.Home, Routes.History), s.toList())
    }

    @Test
    fun goingBackToHomeLeavesOnlyHome() {
        val s = stack(Routes.Home, Routes.Account)
        s.navigateToTopLevel(Routes.Home)
        assertEquals(listOf<NavKey>(Routes.Home), s.toList())
    }
}
