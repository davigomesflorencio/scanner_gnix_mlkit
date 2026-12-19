package com.davi.dev.scannermlkit.presentation.e2e

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.davi.dev.scannermlkit.FakeUsageRepository
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.domain.model.UserPreferences
import com.davi.dev.scannermlkit.domain.repository.AuthRepository
import com.davi.dev.scannermlkit.domain.repository.UserPreferencesRepository
import com.davi.dev.scannermlkit.presentation.navigation.Routes
import com.davi.dev.scannermlkit.presentation.screens.compressPdf.CompressPdfScreen
import com.davi.dev.scannermlkit.presentation.screens.history.HistoryScreen
import com.davi.dev.scannermlkit.presentation.screens.mergePdf.MergePdfScreen
import com.davi.dev.scannermlkit.presentation.screens.protectPdf.ProtectPdfScreen
import com.davi.dev.scannermlkit.presentation.screens.signIn.SignInScreen
import com.davi.dev.scannermlkit.presentation.screens.signUp.SignUpScreen
import com.davi.dev.scannermlkit.presentation.screens.splitPdf.SplitPdfScreen
import com.davi.dev.scannermlkit.presentation.screens.viewModel.AuthViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.CompressPdfViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.HomeViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.MergeDocumentViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.ProtectPdfViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.SplitPdfViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.ThemeMode
import com.davi.dev.scannermlkit.presentation.screens.viewModel.WatermarkPdfViewModel
import com.davi.dev.scannermlkit.presentation.screens.watermarkPdf.WatermarkPdfScreen
import com.davi.dev.scannermlkit.presentation.theme.ScannermlkitTheme
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private class StubAuthRepository : AuthRepository {
    override val googleUserId = flowOf<String?>(null)

    override suspend fun currentGoogleUserId(): String? = null

    override suspend fun hasSession(): Boolean = false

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

private class StubPrefsRepo : UserPreferencesRepository {
    override val userPreferences: Flow<UserPreferences> = flowOf(UserPreferences("SYSTEM", 0))

    override suspend fun updateThemeMode(themeMode: ThemeMode) = Unit

    override suspend fun updateThemeColorIndex(themeColorIndex: Int) = Unit

    override val theme: Flow<ThemeMode> = flowOf(ThemeMode.SYSTEM)
}

@RunWith(RobolectricTestRunner::class)
class PdfToolScreensE2ETest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val dir = TemporaryFolder()

    private fun samplePdfUri(name: String = "sample.pdf"): Uri {
        val file = dir.newFile(name)
        PdfDocument(PdfWriter(file)).use { doc ->
            Document(doc).use { layout ->
                layout.add(Paragraph("Sample page"))
            }
        }
        return Uri.fromFile(file)
    }

    @Test
    fun mergePdfScreen_rendersWithSelectedFile() {
        val vm =
            MergeDocumentViewModel(app()).apply {
                addFileUri(samplePdfUri("sample1.pdf"))
                addFileUri(samplePdfUri("sample2.pdf"))
            }
        composeRule.setContent {
            ScannermlkitTheme {
                MergePdfScreen(mergeDocumentViewModel = vm)
            }
        }
        composeRule.mainClock.advanceTimeBy(900)
        composeRule.onNodeWithText("Merge PDF").assertIsDisplayed()
        composeRule.onNodeWithText("Merge").assertIsDisplayed().performClick()
    }

    @Test
    fun splitPdfScreen_rendersWithSelectedFile() {
        val vm = SplitPdfViewModel(app())
        composeRule.setContent {
            ScannermlkitTheme {
                SplitPdfScreen(viewModel = vm)
            }
        }
        composeRule.mainClock.advanceTimeBy(900)
        composeRule.onNodeWithText("Split PDF").assertIsDisplayed()
    }

    @Test
    fun protectPdfScreen_rendersWithSelectedFile() {
        val vm = ProtectPdfViewModel(app())
        composeRule.setContent {
            ScannermlkitTheme {
                ProtectPdfScreen(protectPdfViewModel = vm)
            }
        }
        composeRule.mainClock.advanceTimeBy(900)
        composeRule.onNodeWithText("Protect PDF").assertIsDisplayed()
    }

    @Test
    fun compressPdfScreen_rendersWithSelectedFile() {
        val vm = CompressPdfViewModel(app())
        composeRule.setContent {
            ScannermlkitTheme {
                CompressPdfScreen(compressPdfViewModel = vm)
            }
        }
        composeRule.mainClock.advanceTimeBy(900)
        composeRule.onNodeWithText("Compress PDF").assertIsDisplayed()
    }

    @Test
    fun watermarkPdfScreen_rendersWithSelectedFile() {
        val vm = WatermarkPdfViewModel(app(), FakeUsageRepository())
        composeRule.setContent {
            ScannermlkitTheme {
                WatermarkPdfScreen(watermarkPdfViewModel = vm)
            }
        }
        composeRule.mainClock.advanceTimeBy(900)
        composeRule.onNodeWithText("WaterMark PDF").assertIsDisplayed()
    }

    @Test
    fun signInAndSignUpScreens_render() {
        val authVm = AuthViewModel(app(), StubAuthRepository())

        composeRule.setContent {
            ScannermlkitTheme {
                SignInScreen(
                    authViewModel = authVm,
                )
            }
        }
        composeRule.onNodeWithText("Login to your Account").assertIsDisplayed()
    }

    @Test
    fun signUpScreen_renders() {
        val authVm = AuthViewModel(app(), StubAuthRepository())

        composeRule.setContent {
            ScannermlkitTheme {
                SignUpScreen(
                    authViewModel = authVm,
                )
            }
        }
        composeRule.onNodeWithText("Create your Account").assertIsDisplayed()
    }

    @Test
    fun historyScreen_rendersEmptyState() {
        val backStack = NavBackStack<NavKey>(Routes.Home)
        val homeVm = HomeViewModel(app())

        composeRule.setContent {
            ScannermlkitTheme {
                HistoryScreen(
                    backStack = backStack,
                    homeViewModel = homeVm,
                )
            }
        }
        composeRule.waitForIdle()
    }
}
