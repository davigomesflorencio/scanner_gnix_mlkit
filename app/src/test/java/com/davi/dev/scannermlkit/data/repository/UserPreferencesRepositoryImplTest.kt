package com.davi.dev.scannermlkit.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.davi.dev.scannermlkit.domain.model.UserPreferences
import com.davi.dev.scannermlkit.presentation.screens.viewModel.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class UserPreferencesRepositoryImplTest {
    @get:Rule
    val dir = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + Job())

    private val repository by lazy {
        UserPreferencesRepositoryImpl(PreferenceDataStoreFactory.create(scope = scope) { dir.newFile("prefs.preferences_pb").also { it.delete() } })
    }

    @After
    fun tearDown() = scope.cancel()

    private fun failingWith(error: Throwable) = UserPreferencesRepositoryImpl(
        object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw error }

            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences = error("unused")
        },
    )

    @Test
    fun defaultsToTheSystemThemeAndTheFirstColor() = runBlocking {
        assertEquals(UserPreferences("SYSTEM", 0), repository.userPreferences.first())
        assertEquals(ThemeMode.SYSTEM, repository.theme.first())
    }

    @Test
    fun updateThemeMode_isStoredAndRead() = runBlocking {
        repository.updateThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, repository.theme.first())
        assertEquals("DARK", repository.userPreferences.first().themeMode)
    }

    @Test
    fun updateThemeColorIndex_isStoredAndRead() = runBlocking {
        repository.updateThemeColorIndex(3)
        assertEquals(3, repository.userPreferences.first().themeColorIndex)
    }

    @Test
    fun updatingOneSettingKeepsTheOther() = runBlocking {
        repository.updateThemeMode(ThemeMode.LIGHT)
        repository.updateThemeColorIndex(2)
        assertEquals(UserPreferences("LIGHT", 2), repository.userPreferences.first())
    }

    @Test
    fun anIoErrorFallsBackToTheDefaults() = runBlocking {
        val broken = failingWith(IOException("disk"))
        assertEquals(UserPreferences("SYSTEM", 0), broken.userPreferences.first())
        assertEquals(ThemeMode.SYSTEM, broken.theme.first())
    }

    @Test
    fun otherErrorsAreNotSwallowed() {
        val broken = failingWith(IllegalStateException("bug"))
        assertThrows(IllegalStateException::class.java) { runBlocking { broken.userPreferences.first() } }
        assertThrows(IllegalStateException::class.java) { runBlocking { broken.theme.first() } }
    }
}
