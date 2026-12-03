package com.davi.dev.scannermlkit.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.davi.dev.scannermlkit.R

@Composable
fun GoogleSignInButton(
    isLoading: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth(.8f),
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = !isLoading,
        modifier = modifier,
    ) {
        // Same 20dp slot for the spinner and the logo, and the label never goes away, so the button does not jump while loading.
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Image(painter = painterResource(id = R.drawable.ic_google), contentDescription = null)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(R.string.continue_with_google),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
