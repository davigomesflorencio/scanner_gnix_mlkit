package com.davi.dev.scannermlkit.presentation.screens.viewModel

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.domain.repository.AppLanguage
import com.davi.dev.scannermlkit.domain.repository.AppLocaleManager
import com.davi.dev.scannermlkit.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM,
}

data class ThemeColor(
    @StringRes val name: Int,
    val color: Color,
)

private object NoOpAppLocaleManager : AppLocaleManager {
    override fun getCurrentLanguage(): AppLanguage = AppLanguage.SYSTEM

    override fun setLanguage(language: AppLanguage) = Unit
}

class AccountViewModel(
    private val repository: UserPreferencesRepository,
    private val localeManager: AppLocaleManager = NoOpAppLocaleManager,
) : ViewModel() {
    var themeMode by mutableStateOf(ThemeMode.SYSTEM)
        private set

    val languageOptions = AppLanguage.entries

    var selectedLanguage by mutableStateOf(localeManager.getCurrentLanguage())
        private set

    val colorOptions =
        listOf(
            ThemeColor(R.string.color_pink, Color(0XFFb6407f)),
            ThemeColor(R.string.color_blue, Color(0xFF2196F3)),
            ThemeColor(R.string.color_green, Color(0xFF4CAF50)),
            ThemeColor(R.string.color_red, Color(0xFFF44336)),
            ThemeColor(R.string.color_purple, Color(0xFF9C27B0)),
            ThemeColor(R.string.color_orange, Color(0xFFFF9800)),
        )

    var selectedColor by mutableStateOf(colorOptions[0])
        private set

    init {
        repository.theme
            .onEach { mode ->
                themeMode = mode
            }.launchIn(viewModelScope)

        repository.userPreferences
            .onEach { preferences ->
                selectedColor = colorOptions.getOrElse(preferences.themeColorIndex) { colorOptions[0] }
            }.launchIn(viewModelScope)
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(mode)
        }
    }

    fun setColor(color: ThemeColor) {
        val index = colorOptions.indexOf(color)
        if (index != -1) {
            viewModelScope.launch {
                repository.updateThemeColorIndex(index)
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        selectedLanguage = language
        localeManager.setLanguage(language)
    }

    val appVersion = "1.7.0"
    val supportEmail = "davigomesflorencio@gmail.com"
}
