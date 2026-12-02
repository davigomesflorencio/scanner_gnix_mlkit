package com.davi.dev.scannermlkit.presentation.components.feedback

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.davi.dev.scannermlkit.R

enum class MessageType { Success, Error, Info }

data class UiMessage(
    val text: String,
    val type: MessageType,
)

fun interface Feedback {
    fun show(
        message: String,
        type: MessageType,
    )
}

// No-op default keeps previews and screens outside AppNavHost from crashing.
val LocalFeedback = staticCompositionLocalOf { Feedback { _, _ -> } }

class FeedbackVisuals(
    override val message: String,
    val type: MessageType,
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = SnackbarDuration.Short
}

@Composable
fun FeedbackHost(
    state: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState = state, modifier = modifier) { data ->
        FeedbackCard(data)
    }
}

@Composable
private fun FeedbackCard(data: SnackbarData) {
    val visuals = data.visuals as? FeedbackVisuals
    val type = visuals?.type ?: MessageType.Info
    val colors = MaterialTheme.colorScheme
    val (container, content) =
        when (type) {
            MessageType.Success -> colors.primaryContainer to colors.onPrimaryContainer
            MessageType.Error -> colors.errorContainer to colors.onErrorContainer
            MessageType.Info -> colors.surfaceContainerHigh to colors.onSurface
        }
    val icon =
        when (type) {
            MessageType.Success -> Icons.Default.CheckCircle
            MessageType.Error -> Icons.Default.Warning
            MessageType.Info -> Icons.Default.Info
        }
    val title =
        when (type) {
            MessageType.Success -> R.string.feedback_success_title
            MessageType.Error -> R.string.feedback_error_title
            MessageType.Info -> R.string.feedback_info_title
        }

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
    ) {
        Card(
            onClick = { data.dismiss() },
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Icon(icon, contentDescription = null)
                Column {
                    Text(
                        stringResource(title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        data.visuals.message,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                    )
                }
            }
        }
    }
}
