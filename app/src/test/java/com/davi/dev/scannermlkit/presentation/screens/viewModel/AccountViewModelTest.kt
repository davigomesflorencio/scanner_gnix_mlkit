package com.davi.dev.scannermlkit.presentation.screens.viewModel

import com.davi.dev.scannermlkit.domain.model.UserPreferences
import com.davi.dev.scannermlkit.domain.repository.AppLanguage
import com.davi.dev.scannermlkit.domain.repository.AppLocaleManager
import com.davi.dev.scannermlkit.domain.repository.UserPreferencesRepository
import com.davi.dev.scannermlkit.waitUntil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private class FakeRepository : UserPreferencesRepository {
    val mode = MutableStateFlow(ThemeMode.SYSTEM)
    val colorIndex = MutableStateFlow(0)
    val modeUpdates = mutableListOf<ThemeMode>()
    val colorUpdates = mutableListOf<Int>()

    override val userPreferences: Flow<UserPreferences> = combine(mode, colorIndex) { m, i -> UserPreferences(m.name, i) }
    override val theme: Flow<ThemeMode> = mode

    override suspend fun updateThemeMode(themeMode: ThemeMode) {
        modeUpdates += themeMode
        mode.value = themeMode
    }

    override suspend fun updateThemeColorIndex(themeColorIndex: Int) {
        colorUpdates += themeColorIndex
        colorIndex.value = themeColorIndex
    }
}

private class FakeLocaleManager(
    initial: AppLanguage = AppLanguage.SYSTEM,
) : AppLocaleManager {
    var current: AppLanguage = initial
    val updates = mutableListOf<AppLanguage>()

    override fun getCurrentLanguage(): AppLanguage = current

    override fun setLanguage(language: AppLanguage) {
        current = language
        updates += language
    }
}

@RunWith(RobolectricTestRunner::class)
class AccountViewModelTest {
    private val repository = FakeRepository()
    private val localeManager = FakeLocaleManager()
    private val vm = AccountViewModel(repository, localeManager)

    @Test
    fun startsWithTheSystemThemeAndTheFirstColor() {
        assertEquals(ThemeMode.SYSTEM, vm.themeMode)
        assertEquals(vm.colorOptions[0], vm.selectedColor)
    }

    @Test
    fun followsTheStoredThemeAndColor() {
        repository.mode.value = ThemeMode.DARK
        repository.colorIndex.value = 2
        waitUntil { vm.themeMode == ThemeMode.DARK && vm.selectedColor == vm.colorOptions[2] }
    }

    @Test
    fun anOutOfRangeStoredColorFallsBackToTheFirst() {
        repository.colorIndex.value = 99
        waitUntil { repository.colorIndex.value == 99 }
        assertEquals(vm.colorOptions[0], vm.selectedColor)
    }

    @Test
    fun setTheme_savesTheMode() {
        vm.setTheme(ThemeMode.LIGHT)
        waitUntil { repository.modeUpdates == listOf(ThemeMode.LIGHT) }
        waitUntil { vm.themeMode == ThemeMode.LIGHT }
    }

    @Test
    fun setColor_savesTheIndexOfTheOption() {
        vm.setColor(vm.colorOptions[3])
        waitUntil { repository.colorUpdates == listOf(3) }
    }

    @Test
    fun setColor_ignoresAColorThatIsNotAnOption() {
        vm.setColor(ThemeColor(vm.colorOptions[0].name, androidx.compose.ui.graphics.Color.Magenta))
        Thread.sleep(200)
        assertTrue(repository.colorUpdates.isEmpty())
    }

    @Test
    fun startsWithCurrentLocaleManagerLanguage() {
        val defaultVm = AccountViewModel(repository)
        assertEquals(AppLanguage.SYSTEM, defaultVm.selectedLanguage)
        defaultVm.setLanguage(AppLanguage.ENGLISH)
        assertEquals(AppLanguage.ENGLISH, defaultVm.selectedLanguage)

        val spanishVm = AccountViewModel(repository, FakeLocaleManager(AppLanguage.SPANISH))
        assertEquals(AppLanguage.SPANISH, spanishVm.selectedLanguage)
    }

    @Test
    fun setLanguage_updatesSelectedLanguageAndLocaleManager() {
        vm.setLanguage(AppLanguage.PORTUGUESE)
        assertEquals(AppLanguage.PORTUGUESE, vm.selectedLanguage)
        assertEquals(listOf(AppLanguage.PORTUGUESE), localeManager.updates)
    }

    @Test
    fun appLanguage_fromTagMapsSupportedTagsAndRegionalVariants() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en-US"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es-ES"))
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromTag("pt"))
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromTag("pt-BR"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("fr"))
    }
}
