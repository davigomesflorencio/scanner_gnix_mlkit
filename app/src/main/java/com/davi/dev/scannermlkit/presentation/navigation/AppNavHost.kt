package com.davi.dev.scannermlkit.presentation.navigation

import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.presentation.components.appBar.AppBar
import com.davi.dev.scannermlkit.presentation.components.bottomBar.BottomBar
import com.davi.dev.scannermlkit.presentation.components.feedback.Feedback
import com.davi.dev.scannermlkit.presentation.components.feedback.FeedbackHost
import com.davi.dev.scannermlkit.presentation.components.feedback.FeedbackVisuals
import com.davi.dev.scannermlkit.presentation.components.feedback.LocalFeedback
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.presentation.screens.account.AccountScreen
import com.davi.dev.scannermlkit.presentation.screens.compressPdf.CompressPdfScreen
import com.davi.dev.scannermlkit.presentation.screens.history.HistoryScreen
import com.davi.dev.scannermlkit.presentation.screens.home.Home
import com.davi.dev.scannermlkit.presentation.screens.home.PdfAction
import com.davi.dev.scannermlkit.presentation.screens.legal.PrivacyPolicyTermsScreen
import com.davi.dev.scannermlkit.presentation.screens.loginRequired.GoogleLoginRequiredScreen
import com.davi.dev.scannermlkit.presentation.screens.mergePdf.MergePdfScreen
import com.davi.dev.scannermlkit.presentation.screens.paywall.PaywallScreen
import com.davi.dev.scannermlkit.presentation.screens.protectPdf.ProtectPdfScreen
import com.davi.dev.scannermlkit.presentation.screens.scannerDocument.ScannerDocument
import com.davi.dev.scannermlkit.presentation.screens.scannerQrCode.ScannerQrCode
import com.davi.dev.scannermlkit.presentation.screens.selectDocumentPdf.SelectDocumentViewer
import com.davi.dev.scannermlkit.presentation.screens.signIn.SignInScreen
import com.davi.dev.scannermlkit.presentation.screens.signUp.SignUpScreen
import com.davi.dev.scannermlkit.presentation.screens.splash.SplashScreen
import com.davi.dev.scannermlkit.presentation.screens.splitPdf.SplitPdfScreen
import com.davi.dev.scannermlkit.presentation.screens.viewDocumentPdf.ViewDocumentPdf
import com.davi.dev.scannermlkit.presentation.screens.viewModel.AccountViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.AuthState
import com.davi.dev.scannermlkit.presentation.screens.viewModel.AuthViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.CompressPdfViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.HomeViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.MergeDocumentViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.ProtectPdfViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.ScannerDocumentViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.ScannerQrCodeViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.SplitPdfViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.UsageViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.WatermarkPdfViewModel
import com.davi.dev.scannermlkit.presentation.screens.watermarkPdf.WatermarkPdfScreen
import com.davi.dev.scannermlkit.presentation.screens.welcome.WelcomeScreen
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppNavHost(
    scannerQrCodeViewModel: ScannerQrCodeViewModel = viewModel(),
    scannerDocumentViewModel: ScannerDocumentViewModel = viewModel(),
    mergeDocumentViewModel: MergeDocumentViewModel = viewModel(),
    splitPdfViewModel: SplitPdfViewModel = viewModel(),
    protectPdfViewModel: ProtectPdfViewModel = viewModel(),
    compressPdfViewModel: CompressPdfViewModel = viewModel(),
    watermarkPdfViewModel: WatermarkPdfViewModel = viewModel(),
    homeViewModel: HomeViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    accountViewModel: AccountViewModel = viewModel(),
    usageViewModel: UsageViewModel = viewModel(),
) {
    val backStack = rememberNavBackStack(Routes.Splash)
    val activity = LocalActivity.current
    val authState by authViewModel.authState.collectAsState()
    val isPremium by usageViewModel.isPremium.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val goHome: () -> Unit = {
        backStack.clear()
        backStack.add(Routes.Home)
    }
    val feedback =
        remember {
            Feedback { message, type ->
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(FeedbackVisuals(message, type))
                }
            }
        }
    val offlineMessage = stringResource(R.string.usage_check_offline)
    val avatarUrl = remember(authState) { authViewModel.currentAvatarUrl() }

    val options =
        GmsDocumentScannerOptions
            .Builder()
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_PDF)
            .build()
    val documentScanner = GmsDocumentScanning.getClient(options)

    val scannerActivityResultLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartIntentSenderForResult(),
            onResult = {
                scannerDocumentViewModel.handleScanResult(it.resultCode, it.data)
            },
        )

    CompositionLocalProvider(LocalFeedback provides feedback) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { FeedbackHost(snackbarHostState) },
            topBar = {
                if (backStack.last() !in listOf(Routes.Splash, Routes.Welcome) && backStack.last() !is Routes.ViewDocument) {
                    AppBar(
                        backStack = backStack,
                        homeViewModel = homeViewModel,
                        avatarUrl = avatarUrl,
                        isSignedIn = authState is AuthState.Success,
                        isPremium = isPremium,
                    )
                }
            },
            bottomBar = {
                if (backStack.last() in listOf(Routes.Home, Routes.History, Routes.ScanDocument, Routes.Account)) {
                    BottomBar(backStack)
                }
            },
            floatingActionButton = {
                if (backStack.lastOrNull() is Routes.ScanDocument) {
                    FloatingActionButton(
                        onClick = {
                            scannerDocumentViewModel.cleanScan()
                            scannerDocumentViewModel.startScan(
                                scanner = documentScanner,
                                activity = activity!!,
                                scannerLauncher = scannerActivityResultLauncher,
                            )
                        },
                        modifier =
                        Modifier
                            .padding(bottom = 8.dp)
                            .clip(RoundedPolygon(MaterialShapes.Arch).toShape(0)),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_scan_pdf),
                            contentDescription = stringResource(R.string.scanner_pdf),
                        )
                    }
                } else if (backStack.lastOrNull() is Routes.Home) {
                    FloatingActionButton(
                        onClick = {
                            scannerDocumentViewModel.setUri(null)
                            backStack.add(Routes.SelectViewDocument)
                        },
                        modifier =
                        Modifier
                            .padding(bottom = 8.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_file_search),
                            contentDescription = stringResource(R.string.file_scan_pdf),
                        )
                    }
                }
            },
        ) { contentPadding ->
            Column(
                modifier =
                Modifier
                    .padding(contentPadding)
                    .fillMaxSize(),
            ) {
                NavDisplay(
                    backStack = backStack,
                    onBack = { backStack.removeLastOrNull() },
                    transitionSpec = {
                        val isForward = targetState.entries.size > initialState.entries.size

                        if (isForward) {
                            slideInHorizontally { it } + fadeIn() togetherWith
                                slideOutHorizontally { -it } + fadeOut()
                        } else {
                            slideInHorizontally { -it } + fadeIn() togetherWith
                                slideOutHorizontally { it } + fadeOut()
                        }
                    },
                    popTransitionSpec = {
                        val isPop = targetState.entries.size > initialState.entries.size

                        if (isPop) {
                            slideInHorizontally { -it } + fadeIn() togetherWith
                                slideOutHorizontally { it } + fadeOut()
                        } else {
                            slideInHorizontally { it } + fadeIn() togetherWith
                                slideOutHorizontally { -it } + fadeOut()
                        }
                    },
                    entryProvider = { key ->
                        when (key) {
                            is Routes.Splash -> {
                                NavEntry(key) {
                                    SplashScreen(backStack = backStack)
                                }
                            }

                            is Routes.Welcome -> {
                                NavEntry(key) {
                                    WelcomeScreen(
                                        onNavigateToHome = {
                                            backStack.removeLastOrNull()
                                        },
                                        onNavigateToSignIn = {
                                            backStack.add(Routes.SignIn)
                                        },
                                        onNavigateToSignUp = {
                                            backStack.removeLastOrNull()
                                            backStack.add(Routes.SignUp)
                                        },
                                        authViewModel = authViewModel,
                                    )
                                }
                            }

                            is Routes.SignIn -> {
                                NavEntry(key) {
                                    SignInScreen(
                                        onNavigateToHome = {
                                            backStack.clear()
                                            backStack.add(Routes.Home)
                                        },
                                        authViewModel = authViewModel,
                                    )
                                }
                            }

                            is Routes.SignUp -> {
                                NavEntry(key) {
                                    SignUpScreen(
                                        onNavigateToSignIn = {
                                            backStack.removeLastOrNull()
                                            backStack.add(Routes.SignIn)
                                        },
                                        onNavigateToHome = {
                                            backStack.clear()
                                            backStack.add(Routes.Home)
                                        },
                                        authViewModel = authViewModel,
                                    )
                                }
                            }

                            is Routes.Home -> {
                                NavEntry(key) {
                                    Home(backStack, homeViewModel, scannerDocumentViewModel) { action, file ->
                                        val uri = file.toUri()
                                        when (action) {
                                            PdfAction.Split -> {
                                                splitPdfViewModel.selectPdf(uri)
                                                backStack.add(Routes.SplitPdf)
                                            }

                                            PdfAction.Merge -> {
                                                mergeDocumentViewModel.addFileUri(uri)
                                                backStack.add(Routes.MergePdf)
                                            }

                                            PdfAction.Protect -> {
                                                protectPdfViewModel.selectPdf(uri)
                                                backStack.add(Routes.ProtectPdf)
                                            }

                                            PdfAction.Compress -> {
                                                compressPdfViewModel.selectPdf(uri)
                                                backStack.add(Routes.CompressPdf)
                                            }
                                        }
                                    }
                                }
                            }

                            is Routes.ScanDocument -> {
                                NavEntry(key) {
                                    ScannerDocument(viewModel = scannerDocumentViewModel)
                                }
                            }

                            is Routes.ScanQrCode -> {
                                NavEntry(key) {
                                    ScannerQrCode(viewModel = scannerQrCodeViewModel)
                                }
                            }

                            is Routes.SelectViewDocument -> {
                                NavEntry(key) {
                                    SelectDocumentViewer(backStack, scannerDocumentViewModel)
                                }
                            }

                            is Routes.History -> {
                                NavEntry(key) {
                                    HistoryScreen(backStack, homeViewModel)
                                }
                            }

                            is Routes.ViewDocument -> {
                                NavEntry(key) {
                                    ViewDocumentPdf(key.filePath, onBack = { backStack.removeLastOrNull() })
                                }
                            }

                            is Routes.MergePdf -> {
                                NavEntry(key) {
                                    MergePdfScreen(mergeDocumentViewModel, onSuccess = goHome)
                                }
                            }

                            is Routes.SplitPdf -> {
                                NavEntry(key) {
                                    SplitPdfScreen(splitPdfViewModel, onSuccess = goHome)
                                }
                            }

                            is Routes.ProtectPdf -> {
                                NavEntry(key) {
                                    ProtectPdfScreen(protectPdfViewModel, onSuccess = goHome)
                                }
                            }

                            is Routes.CompressPdf -> {
                                NavEntry(key) {
                                    CompressPdfScreen(compressPdfViewModel = compressPdfViewModel, onSuccess = goHome)
                                }
                            }

                            is Routes.WatermarkPdf -> {
                                NavEntry(key) {
                                    WatermarkPdfScreen(
                                        watermarkPdfViewModel = watermarkPdfViewModel,
                                        onSuccess = goHome,
                                        onBlocked = { check -> backStack.handleBlocked(check) { feedback.show(offlineMessage, MessageType.Error) } },
                                    )
                                }
                            }

                            is Routes.GoogleLoginRequired -> {
                                NavEntry(key) {
                                    GoogleLoginRequiredScreen(authViewModel = authViewModel, onDone = { backStack.removeLastOrNull() })
                                }
                            }

                            is Routes.Paywall -> {
                                NavEntry(key) {
                                    PaywallScreen(
                                        limitReached = key.limitReached,
                                        onBack = { backStack.removeLastOrNull() },
                                        onLoginRequired = { backStack.add(Routes.GoogleLoginRequired) },
                                        onPrivacy = { backStack.add(Routes.PrivacyPolicyTerms) },
                                    )
                                }
                            }

                            is Routes.Account -> {
                                NavEntry(key) {
                                    AccountScreen(
                                        backStack = backStack,
                                        viewModel = accountViewModel,
                                        isLoggedIn = authState is AuthState.Success,
                                        isPremium = isPremium,
                                        onSignIn = { backStack.add(Routes.Welcome) },
                                        onSignOut = {
                                            authViewModel.signOut()
                                        },
                                    )
                                }
                            }

                            is Routes.PrivacyPolicyTerms -> {
                                NavEntry(key) {
                                    PrivacyPolicyTermsScreen()
                                }
                            }

                            else -> {
                                error("Unknown route: $key")
                            }
                        }
                    },
                )
            }
        }
    }
}
