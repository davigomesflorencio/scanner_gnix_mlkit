package com.davi.dev.scannermlkit.presentation.screens.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.presentation.navigation.Routes
import com.davi.dev.scannermlkit.presentation.theme.ScannermlkitTheme
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(backStack: NavBackStack<NavKey>) {
    // login is optional: always go to Home, the user signs in later from the Account tab
    LaunchedEffect(Unit) {
        delay(2000)
        backStack.removeLastOrNull()
        backStack.add(Routes.Home)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.scanner),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.size(160.dp),
        )
    }
}

@Preview
@Composable
fun previewSplashScreen() {
    ScannermlkitTheme {
        SplashScreen(rememberNavBackStack())
    }
}
