package com.davi.dev.scannermlkit.presentation.screens.viewModel

import com.davi.dev.scannermlkit.Collector
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.clearPdfs
import com.davi.dev.scannermlkit.pdf
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.uri
import com.davi.dev.scannermlkit.waitUntil
import com.davi.dev.scannermlkit.widths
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
class MergeDocumentViewModelTest {
    private val application = app()
    private lateinit var vm: MergeDocumentViewModel

    @Before
    fun setUp() {
        application.clearPdfs()
        vm = MergeDocumentViewModel(application)
    }

    @After
    fun tearDown() = application.clearPdfs()

    @Test
    fun addFileUri_ignoresDuplicates() {
        val a = application.pdf("a.pdf", 100f).uri()
        vm.addFileUri(a)
        vm.addFileUri(a)
        assertEquals(listOf(a), vm.pdfFilesUri.value)
    }

    @Test
    fun removeFileUri_dropsOnlyThatFile() {
        val a = application.pdf("a.pdf", 100f).uri()
        val b = application.pdf("b.pdf", 200f).uri()
        vm.addFileUri(a)
        vm.addFileUri(b)
        vm.removeFileUri(a)
        assertEquals(listOf(b), vm.pdfFilesUri.value)
    }

    @Test
    fun mergePdf_withoutFilesDoesNothing() {
        val messages = Collector(vm.mergeStatus)
        vm.mergePdf("out")
        Thread.sleep(200)
        assertTrue(messages.items.isEmpty())
        assertFalse(File(application.filesDir, "out.pdf").exists())
    }

    @Test
    fun mergePdf_writesTheFilesInOrderReportsSuccessAndClearsTheList() {
        vm.addFileUri(application.pdf("a.pdf", 100f, 200f).uri())
        vm.addFileUri(application.pdf("b.pdf", 300f).uri())
        val messages = Collector(vm.mergeStatus)

        vm.mergePdf("out")
        waitUntil { messages.items.isNotEmpty() }

        assertEquals(MessageType.Success, messages.items.first().type)
        assertEquals(listOf(100f, 200f, 300f), File(application.filesDir, "out.pdf").widths())
        assertTrue(vm.pdfFilesUri.value.isEmpty())
    }

    @Test
    fun mergePdf_reportsAnErrorWhenOneOfTheFilesIsGone() {
        vm.addFileUri(application.pdf("a.pdf", 100f).uri())
        vm.addFileUri(File(application.filesDir, "missing.pdf").let { android.net.Uri.fromFile(it) })
        val messages = Collector(vm.mergeStatus)

        vm.mergePdf("out")
        waitUntil(timeoutMs = 3_000) { messages.items.isNotEmpty() }

        assertEquals(MessageType.Error, messages.items.first().type)
    }
}
