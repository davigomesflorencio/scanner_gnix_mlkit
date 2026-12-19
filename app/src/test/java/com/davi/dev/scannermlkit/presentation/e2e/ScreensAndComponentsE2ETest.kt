package com.davi.dev.scannermlkit.presentation.e2e

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.davi.dev.scannermlkit.FakeBillingRepository
import com.davi.dev.scannermlkit.FakeUsageRepository
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.domain.repository.AuthRepository
import com.davi.dev.scannermlkit.presentation.components.CardIntroduction
import com.davi.dev.scannermlkit.presentation.components.CustomCircularProgress
import com.davi.dev.scannermlkit.presentation.components.CustomContainedLoadingIndicator
import com.davi.dev.scannermlkit.presentation.components.CustomDivider
import com.davi.dev.scannermlkit.presentation.components.ExpandableFabGroup
import com.davi.dev.scannermlkit.presentation.components.GoogleSignInButton
import com.davi.dev.scannermlkit.presentation.components.PdfOperation
import com.davi.dev.scannermlkit.presentation.components.PdfOperationAnimation
import com.davi.dev.scannermlkit.presentation.components.bottomBar.BottomBar
import com.davi.dev.scannermlkit.presentation.components.feedback.Feedback
import com.davi.dev.scannermlkit.presentation.components.feedback.FeedbackHost
import com.davi.dev.scannermlkit.presentation.components.feedback.FeedbackVisuals
import com.davi.dev.scannermlkit.presentation.components.feedback.LocalFeedback
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.presentation.navigation.Routes
import com.davi.dev.scannermlkit.presentation.screens.home.FunctionsHomeApp
import com.davi.dev.scannermlkit.presentation.screens.home.PdfAction
import com.davi.dev.scannermlkit.presentation.screens.loginRequired.GoogleLoginRequiredScreen
import com.davi.dev.scannermlkit.presentation.screens.paywall.PaywallScreen
import com.davi.dev.scannermlkit.presentation.screens.signaturepad.SignaturePadScreen
import com.davi.dev.scannermlkit.presentation.screens.viewModel.AuthViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.PaywallViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.ScannerDocumentViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.SignatureViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.UsageViewModel
import com.davi.dev.scannermlkit.presentation.screens.welcome.WelcomeScreen
import com.davi.dev.scannermlkit.presentation.theme.ScannermlkitTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private class FakeAuthRepo(
    userId: String? = null,
) : AuthRepository {
    override val googleUserId = flowOf(userId)

    override suspend fun currentGoogleUserId() = null

    override suspend fun hasSession() = false

    override fun avatarUrl(): String? = null

    override suspend fun signOut() = Unit

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ) = Unit

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
    ) = Unit

    override suspend fun signInWithGoogleToken(
        idToken: String,
        rawNonce: String,
    ) = Unit
}

@RunWith(RobolectricTestRunner::class)
class ScreensAndComponentsE2ETest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun paywallScreen_rendersFreeAndHandlesPrivacyClick() {
        val paywallVm = PaywallViewModel(app(), FakeBillingRepository(owned = false), FakeAuthRepo())
        var privacyClicks = 0

        composeRule.setContent {
            ScannermlkitTheme {
                PaywallScreen(
                    onBack = {},
                    onLoginRequired = {},
                    onPrivacy = { privacyClicks++ },
                    limitReached = true,
                    viewModel = paywallVm,
                )
            }
        }

        composeRule.onNodeWithText("Free uses finished").assertIsDisplayed()
        composeRule.onNodeWithText("Privacy Policy & Terms of Use").performClick()
        assertEquals(1, privacyClicks)
    }

    @Test
    fun googleLoginRequiredScreen_rendersPrompt() {
        val authVm = AuthViewModel(app(), FakeAuthRepo())

        composeRule.setContent {
            ScannermlkitTheme {
                GoogleLoginRequiredScreen(
                    authViewModel = authVm,
                    onDone = {},
                )
            }
        }

        composeRule.onNodeWithText("Sign in with Google").assertIsDisplayed()
        composeRule.onNodeWithText("Continue with Google").assertIsDisplayed()
    }

    @Test
    fun components_renderAndInteractCorrectly() {
        val backStack = NavBackStack<NavKey>(Routes.Home)
        val scannerVm = ScannerDocumentViewModel(app())
        val usageVm = UsageViewModel(app(), FakeUsageRepository(), FakeBillingRepository(owned = false), FakeAuthRepo())
        var fabClicks = 0
        var googleClicks = 0

        composeRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(Unit) {
                snackbarHostState.showSnackbar(FeedbackVisuals("Saved!", MessageType.Success))
            }
            ScannermlkitTheme {
                CompositionLocalProvider(LocalFeedback provides Feedback { _, _ -> }) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        FeedbackHost(state = snackbarHostState)
                        CardIntroduction(
                            title = "Merge PDF",
                            description = "Combine PDFs",
                            operation = PdfOperation.MERGE,
                        )
                        PdfOperation.entries.forEach { op ->
                            PdfOperationAnimation(operation = op)
                        }
                        Box(modifier = Modifier.height(320.dp)) {
                            FunctionsHomeApp(
                                backStack = backStack,
                                scannerDocumentViewModel = scannerVm,
                                usageViewModel = usageVm,
                            )
                        }
                        CustomDivider()
                        CustomCircularProgress()
                        CustomContainedLoadingIndicator()
                        GoogleSignInButton(onClick = { googleClicks++ })
                        ExpandableFabGroup(
                            expand = true,
                            action1 = { fabClicks++ },
                            action2 = { fabClicks++ },
                        )
                        BottomBar(backStack = backStack)
                    }
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(900)
        composeRule.onNodeWithText("Continue with Google").performScrollTo().performClick()
        assertEquals(1, googleClicks)
        composeRule.onNodeWithText("Account").performScrollTo().performClick()
        assertEquals(5, PdfOperation.entries.size)
        assert(PdfAction.entries.isNotEmpty())
    }

    @Test
    fun welcomeScreen_rendersAndNavigates() {
        val authVm = AuthViewModel(app(), FakeAuthRepo())
        var signInClicks = 0
        var signUpClicks = 0

        composeRule.setContent {
            ScannermlkitTheme {
                WelcomeScreen(
                    onNavigateToHome = {},
                    onNavigateToSignIn = { signInClicks++ },
                    onNavigateToSignUp = { signUpClicks++ },
                    authViewModel = authVm,
                )
            }
        }

        composeRule.onNodeWithText("Sign with password").performClick()
        assertEquals(1, signInClicks)
        composeRule.onNodeWithText("Sign Up").performClick()
        assertEquals(1, signUpClicks)
    }

    @Test
    fun signaturePadScreen_rendersAndClears() {
        val signatureVm = SignatureViewModel()
        composeRule.setContent {
            ScannermlkitTheme {
                SignaturePadScreen(
                    onSignatureConfirmed = {},
                    viewModel = signatureVm,
                )
            }
        }

        composeRule.onNodeWithText("Sign here").assertIsDisplayed()
        composeRule.onNodeWithText("Clear").performClick()
    }

    @Test
    fun pdfOperationAnimations_renderAllVariants() {
        composeRule.setContent {
            ScannermlkitTheme {
                Column {
                    PdfOperation.entries.forEach { op ->
                        PdfOperationAnimation(operation = op)
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(900)
        composeRule.waitForIdle()
    }
}
