package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.net.Uri
import com.davi.dev.scannermlkit.Collector
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.clearPdfs
import com.davi.dev.scannermlkit.domain.pdf.PdfManager
import com.davi.dev.scannermlkit.pdf
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.uri
import com.davi.dev.scannermlkit.waitUntil
import com.davi.dev.scannermlkit.widths
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ProtectPdfViewModelTest {
    private val application = app()
    private lateinit var vm: ProtectPdfViewModel
    private fun out(name: String) = File(application.filesDir, name)

    @Before
    fun setUp() {
        application.clearPdfs()
        vm = ProtectPdfViewModel(application)
    }

    @After
    fun tearDown() = application.clearPdfs()

    @Test
    fun protectPdf_withoutASelectedFileDoesNothing() {
        val messages = Collector(vm.splitStatus)
        vm.protectPdf("p", "pw", "pw")
        Thread.sleep(200)
        assertTrue(messages.items.isEmpty())
    }

    @Test
    fun protectPdf_writesAnEncryptedFileAndClearsTheSelection() {
        vm.selectPdf(application.pdf("a.pdf", 100f).uri())
        val messages = Collector(vm.splitStatus)
        vm.protectPdf("locked", "secret", "secret")
        waitUntil { messages.items.isNotEmpty() }

        assertEquals(MessageType.Success, messages.items.first().type)
        assertTrue(PdfManager.isPdfEncrypted(out("locked.pdf").inputStream()))
        assertNull(vm.selectedPdfUri.value)
    }

    @Test
    fun protectPdf_reportsAnErrorWhenTheSourceIsGone() {
        vm.selectPdf(out("missing.pdf").uri())
        val messages = Collector(vm.splitStatus)
        vm.protectPdf("locked", "secret", "secret")
        waitUntil { messages.items.any { it.type == MessageType.Error } }
    }

    @Test
    fun protectPdf_reportsAnErrorWhenTheFileIsNotAPdf() {
        vm.selectPdf(out("bad.pdf").also { it.writeText("not a pdf") }.uri())
        val messages = Collector(vm.splitStatus)
        vm.protectPdf("locked", "secret", "secret")
        waitUntil { messages.items.any { it.type == MessageType.Error } }
        assertTrue(vm.selectedPdfUri.value != null)
    }
}
