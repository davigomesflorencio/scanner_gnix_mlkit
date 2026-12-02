package com.davi.dev.scannermlkit.presentation.screens.viewModel

import com.davi.dev.scannermlkit.Collector
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.clearPdfs
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.waitUntil
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class HomeViewModelTest {
    private val application = app()
    private lateinit var vm: HomeViewModel
    private lateinit var visible: Collector<List<File>>

    private fun pdf(
        name: String,
        modified: Long,
    ) = File(application.filesDir, name).also {
        it.writeText("x")
        it.setLastModified(modified)
    }

    private fun names() = visible.items.lastOrNull()?.map { it.name }

    private fun startWith(vararg files: Pair<String, Long>) {
        application.clearPdfs()
        files.forEach { (n, m) -> pdf(n, m) }
        vm = HomeViewModel(application)
        visible = Collector(vm.filteredFiles)
    }

    @After
    fun tearDown() = application.clearPdfs()

    @Test
    fun listsTheAppPdfsNewestFirstAndIgnoresOtherFiles() {
        startWith("old.pdf" to 1_000L, "new.pdf" to 3_000L, "notes.txt" to 4_000L, "mid.pdf" to 2_000L)
        waitUntil { names() == listOf("new.pdf", "mid.pdf", "old.pdf") }
    }

    @Test
    fun searchFiltersByNameIgnoringCase() {
        startWith("Report.pdf" to 3_000L, "invoice.pdf" to 2_000L, "reports_2.pdf" to 1_000L)
        waitUntil { names()?.size == 3 }
        vm.onSearchQueryChange("REPORT")
        waitUntil { names() == listOf("Report.pdf", "reports_2.pdf") }
    }

    @Test
    fun clearFilters_resetsTheQueryAndClosesTheSearch() {
        startWith("a.pdf" to 1_000L)
        vm.onSearchActiveChange(true)
        vm.onSearchQueryChange("zzz")
        waitUntil { names() == emptyList<String>() }

        vm.clearFilters()

        assertEquals("", vm.searchQuery.value)
        assertFalse(vm.isSearchActive.value)
        waitUntil { names() == listOf("a.pdf") }
    }

    @Test
    fun deleteFile_removesItAndReportsSuccess() {
        startWith("a.pdf" to 2_000L, "b.pdf" to 1_000L)
        waitUntil { names()?.size == 2 }
        val messages = Collector(vm.saveStatus)

        vm.deleteFile(File(application.filesDir, "a.pdf"))

        waitUntil { messages.items.isNotEmpty() && names() == listOf("b.pdf") }
        assertEquals(MessageType.Success, messages.items.first().type)
        assertFalse(File(application.filesDir, "a.pdf").exists())
    }

    @Test
    fun deleteFile_reportsAnErrorWhenTheFileIsGone() {
        startWith("a.pdf" to 1_000L)
        val messages = Collector(vm.saveStatus)
        vm.deleteFile(File(application.filesDir, "gone.pdf"))
        waitUntil { messages.items.isNotEmpty() }
        assertEquals(MessageType.Error, messages.items.first().type)
    }

    @Test
    fun renameFile_renamesAddsTheExtensionAndUpdatesTheList() {
        startWith("a.pdf" to 1_000L)
        waitUntil { names() == listOf("a.pdf") }
        val messages = Collector(vm.saveStatus)

        vm.renameFile(File(application.filesDir, "a.pdf"), "  renamed  ")

        waitUntil { messages.items.isNotEmpty() && names() == listOf("renamed.pdf") }
        assertEquals(MessageType.Success, messages.items.first().type)
        assertTrue(File(application.filesDir, "renamed.pdf").exists())
    }

    @Test
    fun renameFile_neverOverwritesAnExistingFile() {
        startWith("a.pdf" to 2_000L, "b.pdf" to 1_000L)
        File(application.filesDir, "b.pdf").writeText("keep me")
        val messages = Collector(vm.saveStatus)

        vm.renameFile(File(application.filesDir, "a.pdf"), "b")

        waitUntil { messages.items.isNotEmpty() }
        assertEquals(MessageType.Error, messages.items.first().type)
        assertEquals("keep me", File(application.filesDir, "b.pdf").readText())
        assertTrue(File(application.filesDir, "a.pdf").exists())
    }

    @Test
    fun renameFile_rejectsInvalidCharacters() {
        startWith("a.pdf" to 1_000L)
        val messages = Collector(vm.saveStatus)
        listOf("x/y", "x:y", "x*y", "x?y", "x\\y", "x|y", "x<y", "x>y", "x\"y").forEach { bad ->
            vm.renameFile(File(application.filesDir, "a.pdf"), bad)
        }
        waitUntil { messages.items.size == 9 }
        assertTrue(messages.items.all { it.type == MessageType.Error })
        assertTrue(File(application.filesDir, "a.pdf").exists())
    }

    @Test
    fun markTooltipAsShown_isRemembered() {
        startWith("a.pdf" to 1_000L)
        val shown = Collector(vm.hasShownTooltip)
        waitUntil { shown.items.lastOrNull() == false }
        vm.markTooltipAsShown()
        waitUntil { shown.items.lastOrNull() == true }
    }
}
