package com.davi.dev.scannermlkit.data.repository

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.davi.dev.scannermlkit.domain.repository.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AndroidAppLocaleManagerTest {
    private val context: Application = ApplicationProvider.getApplicationContext()
    private val manager = AndroidAppLocaleManager(context)

    @Test
    fun defaultsToSystemWhenNoAppLocaleIsConfigured() {
        manager.setLanguage(AppLanguage.SYSTEM)
        assertEquals(AppLanguage.SYSTEM, manager.getCurrentLanguage())
    }

    @Test
    fun setLanguage_persistsAndReadsSpanishAndPortugueseAndSystem() {
        manager.setLanguage(AppLanguage.SPANISH)
        assertEquals(AppLanguage.SPANISH, manager.getCurrentLanguage())

        manager.setLanguage(AppLanguage.PORTUGUESE)
        assertEquals(AppLanguage.PORTUGUESE, manager.getCurrentLanguage())

        manager.setLanguage(AppLanguage.ENGLISH)
        assertEquals(AppLanguage.ENGLISH, manager.getCurrentLanguage())

        manager.setLanguage(AppLanguage.SYSTEM)
        assertEquals(AppLanguage.SYSTEM, manager.getCurrentLanguage())
    }
}
