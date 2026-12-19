package com.davi.dev.scannermlkit.presentation.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.davi.dev.scannermlkit.domain.model.UserPreferences
import com.davi.dev.scannermlkit.domain.repository.AppLanguage
import com.davi.dev.scannermlkit.domain.repository.AppLocaleManager
import com.davi.dev.scannermlkit.domain.repository.UserPreferencesRepository
import com.davi.dev.scannermlkit.presentation.navigation.Routes
import com.davi.dev.scannermlkit.presentation.screens.account.AccountScreen
import com.davi.dev.scannermlkit.presentation.screens.legal.PrivacyPolicyTermsScreen
import com.davi.dev.scannermlkit.presentation.screens.viewModel.AccountViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.ThemeMode
import com.davi.dev.scannermlkit.presentation.theme.ScannermlkitTheme
import com.davi.dev.scannermlkit.waitUntil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private class InMemoryPreferencesRepository : UserPreferencesRepository {
    private val mode = MutableStateFlow(ThemeMode.SYSTEM)
    private val colorIndex = MutableStateFlow(0)

    override val userPreferences: Flow<UserPreferences> =
        combine(mode, colorIndex) { m, i -> UserPreferences(m.name, i) }
    override val theme: Flow<ThemeMode> = mode

    override suspend fun updateThemeMode(themeMode: ThemeMode) {
        mode.value = themeMode
    }

    override suspend fun updateThemeColorIndex(themeColorIndex: Int) {
        colorIndex.value = themeColorIndex
    }
}

private class InMemoryLocaleManager : AppLocaleManager {
    var current: AppLanguage = AppLanguage.SYSTEM

    override fun getCurrentLanguage(): AppLanguage = current

    override fun setLanguage(language: AppLanguage) {
        current = language
    }
}

@RunWith(RobolectricTestRunner::class)
class AccountAndSettingsE2ETest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun accountScreen_changesThemeLanguageAndNavigates() {
        val prefs = InMemoryPreferencesRepository()
        val localeManager = InMemoryLocaleManager()
        val viewModel = AccountViewModel(prefs, localeManager)
        val backStack = NavBackStack<NavKey>(Routes.Home)
        var signInClicks = 0

        composeRule.setContent {
            ScannermlkitTheme(
                themeMode = viewModel.themeMode,
                selectedColor = viewModel.selectedColor.color,
            ) {
                AccountScreen(
                    viewModel = viewModel,
                    backStack = backStack,
                    isLoggedIn = false,
                    isPremium = false,
                    onSignIn = { signInClicks++ },
                    onSignOut = {},
                )
            }
        }

        composeRule.onNodeWithText("Dark").performClick()
        waitUntil { viewModel.themeMode == ThemeMode.DARK }

        composeRule.onNodeWithText("Light").performClick()
        waitUntil { viewModel.themeMode == ThemeMode.LIGHT }

        composeRule.onAllNodesWithText("Language").onLast().performScrollTo().performClick()
        composeRule.onNodeWithText("Spanish").assertIsDisplayed().performClick()
        assertEquals(AppLanguage.SPANISH, viewModel.selectedLanguage)
        assertEquals(AppLanguage.SPANISH, localeManager.current)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Sign In"))
        composeRule.onNodeWithText("Sign In").performClick()
        assertEquals(1, signInClicks)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Get Premium"))
        composeRule.onNodeWithText("Get Premium").performClick()
        assertTrue(backStack.last() is Routes.Paywall)
    }

    @Test
    fun privacyPolicyTermsScreen_displaysPolicyAndTerms() {
        composeRule.setContent {
            ScannermlkitTheme {
                PrivacyPolicyTermsScreen()
            }
        }

        composeRule.onNodeWithText("Privacy Policy").assertIsDisplayed()
    }
}
