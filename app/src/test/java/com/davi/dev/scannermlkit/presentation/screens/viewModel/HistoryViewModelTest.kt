package com.davi.dev.scannermlkit.presentation.screens.viewModel

import androidx.paging.testing.asSnapshot
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.clearPdfs
import com.davi.dev.scannermlkit.pdf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HistoryViewModelTest {
    @Before
    @After
    fun clean() = app().clearPdfs()

    private fun names() = runBlocking { HistoryViewModel(app()).documents.asSnapshot().map { it.name } }

    @Test
    fun listsTheStoredPdfsNewestFirst() {
        app().pdf("old.pdf", 100f).setLastModified(1_000)
        app().pdf("new.pdf", 100f).setLastModified(3_000)
        assertEquals(listOf("new.pdf", "old.pdf"), names())
    }

    @Test
    fun anEmptyFolderGivesAnEmptyList() {
        assertEquals(emptyList<String>(), names())
    }
}
