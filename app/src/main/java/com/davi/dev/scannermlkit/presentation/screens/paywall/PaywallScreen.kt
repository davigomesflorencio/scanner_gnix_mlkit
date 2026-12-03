package com.davi.dev.scannermlkit.presentation.screens.paywall

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.presentation.screens.viewModel.PaywallViewModel

@Composable
fun PaywallScreen(
    onBack: () -> Unit,
    onLoginRequired: () -> Unit,
    onPrivacy: () -> Unit,
    limitReached: Boolean = false,
    viewModel: PaywallViewModel = viewModel(),
) {
    val activity = LocalActivity.current
    val isPremium by viewModel.isPremium.collectAsState()
    val plan by viewModel.plan.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val message by viewModel.message.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(16.dp))
        val (title, text) =
            when {
                isPremium -> R.string.premium_active_title to R.string.premium_active_message
                limitReached -> R.string.paywall_title to R.string.paywall_message
                else -> R.string.paywall_upgrade_title to R.string.paywall_upgrade_message
            }
        Text(
            stringResource(title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(text),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))

        if (!isPremium) {
            if (loading) {
                CircularProgressIndicator()
            } else {
                plan?.let {
                    it.trialDays?.let { days ->
                        Text(pluralStringResource(R.plurals.trial_days_free, days, days), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.then_price_per_month, it.price), style = MaterialTheme.typography.titleMedium)
                    } ?: Text(stringResource(R.string.price_per_month, it.price), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                }
                Button(
                    onClick = { activity?.let { viewModel.subscribe(it, onLoginRequired) } },
                    enabled = plan != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(if (plan?.trialDays != null) R.string.start_free_trial else R.string.subscribe))
                }
                TextButton(onClick = { viewModel.restore(onLoginRequired) }) { Text(stringResource(R.string.restore_purchases)) }
            }
            message?.let {
                Text(stringResource(it), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
            }
            Text(
                stringResource(if (plan?.trialDays != null) R.string.trial_terms else R.string.subscription_terms),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            TextButton(onClick = onPrivacy) { Text(stringResource(R.string.privacy_policy_and_terms)) }
        }
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
    }
}
