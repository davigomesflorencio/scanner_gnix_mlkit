package com.davi.dev.scannermlkit.presentation.screens.account

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Support
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.domain.repository.AppLanguage
import com.davi.dev.scannermlkit.presentation.navigation.Routes
import com.davi.dev.scannermlkit.presentation.screens.viewModel.AccountViewModel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.ThemeMode

@Composable
fun AccountScreen(
    viewModel: AccountViewModel,
    backStack: NavBackStack<NavKey>,
    isLoggedIn: Boolean,
    isPremium: Boolean,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    var showLanguageDialog by remember { mutableStateOf(false) }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            languages = viewModel.languageOptions,
            selected = viewModel.selectedLanguage,
            onSelect = { language ->
                showLanguageDialog = false
                viewModel.setLanguage(language)
            },
            onDismiss = { showLanguageDialog = false },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!isPremium) {
            item {
                Button(
                    onClick = dropUnlessResumed { backStack.add(Routes.Paywall()) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    Image(painterResource(R.drawable.ic_crown), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.get_premium), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            SectionTitle(stringResource(R.string.theme))
            SettingsCard {
                val modes =
                    listOf(
                        Triple(ThemeMode.LIGHT, R.string.light, Icons.Default.Brightness7),
                        Triple(ThemeMode.DARK, R.string.dark, Icons.Default.Brightness4),
                        Triple(ThemeMode.SYSTEM, R.string.theme_system, Icons.Default.BrightnessAuto),
                    )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    modes.forEach { (mode, label, icon) ->
                        ThemeModeTile(
                            label = stringResource(label),
                            icon = icon,
                            selected = viewModel.themeMode == mode,
                            onClick = { viewModel.setTheme(mode) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item {
            SectionTitle(stringResource(R.string.primary_color))
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    viewModel.colorOptions.forEach { colorOption ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ColorCircle(
                                color = colorOption.color,
                                selected = viewModel.selectedColor == colorOption,
                                onClick = { viewModel.setColor(colorOption) },
                            )
                            Text(
                                stringResource(colorOption.name),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionTitle(stringResource(R.string.language))
            SettingsCard {
                ListItem(
                    colors = transparentListItem(),
                    headlineContent = { Text(stringResource(R.string.language)) },
                    supportingContent = { Text(stringResource(viewModel.selectedLanguage.labelRes)) },
                    leadingContent = { Icon(Icons.Default.Language, contentDescription = null) },
                    modifier = Modifier.clickable { showLanguageDialog = true },
                )
            }
        }

        item {
            SectionTitle(stringResource(R.string.app_info))
            SettingsCard {
                ListItem(
                    colors = transparentListItem(),
                    headlineContent = { Text(stringResource(R.string.version)) },
                    supportingContent = { Text(viewModel.appVersion) },
                    leadingContent = { Icon(Icons.Default.Info, contentDescription = null) },
                )
                ListItem(
                    colors = transparentListItem(),
                    headlineContent = { Text(stringResource(R.string.support)) },
                    supportingContent = { Text(viewModel.supportEmail) },
                    leadingContent = { Icon(Icons.Default.Support, contentDescription = null) },
                    modifier = Modifier.clickable { /* Handle support click */ },
                )
                ListItem(
                    colors = transparentListItem(),
                    headlineContent = { Text(stringResource(R.string.privacy_policy_and_terms)) },
                    leadingContent = { Icon(Icons.Default.PrivacyTip, contentDescription = null) },
                    modifier = Modifier.clickable { backStack.add(Routes.PrivacyPolicyTerms) },
                )
            }
        }

        // Login is optional, so this is a single row instead of a section.
        item {
            Spacer(Modifier.height(8.dp))
            val tint = if (isLoggedIn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            SettingsCard {
                ListItem(
                    colors = transparentListItem(),
                    headlineContent = {
                        Text(
                            stringResource(if (isLoggedIn) R.string.sign_out else R.string.sign_in),
                            color = tint,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    leadingContent = {
                        Icon(
                            if (isLoggedIn) Icons.AutoMirrored.Filled.Logout else Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            tint = tint,
                        )
                    },
                    modifier = Modifier.clickable { if (isLoggedIn) onSignOut() else onSignIn() },
                )
            }
        }
    }
}

@Composable
private fun LanguagePickerDialog(
    languages: List<AppLanguage>,
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language)) },
        text = {
            Column {
                languages.forEach { language ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(
                                selected = language == selected,
                                role = Role.RadioButton,
                                onClick = { onSelect(language) },
                            )
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                    ) {
                        RadioButton(
                            selected = language == selected,
                            onClick = null,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stringResource(language.labelRes),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun ThemeModeTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val content = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(24.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = content,
            maxLines = 1,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) { Column { content() } }
}

@Composable
private fun transparentListItem() = ListItemDefaults.colors(containerColor = Color.Transparent)

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ColorCircle(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier =
        Modifier
            .size(44.dp)
            .clip(
                if (selected) {
                    RoundedPolygon(MaterialShapes.Sunny).toShape(0)
                } else {
                    CircleShape
                },
            ).background(color)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = stringResource(R.string.check),
                modifier =
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.5f)),
            )
        }
    }
}
