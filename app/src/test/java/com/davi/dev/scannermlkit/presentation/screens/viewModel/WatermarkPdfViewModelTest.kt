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
class WatermarkPdfViewModelTest {
    private val application = app()
    private lateinit var vm: WatermarkPdfViewModel
    private fun out(name: String) = File(application.filesDir, name)

    @Before
    fun setUp() {
        application.clearPdfs()
        vm = WatermarkPdfViewModel(application)
    }

    @After
    fun tearDown() = application.clearPdfs()

    @Test
    fun addWatermark_withoutAFileDoesNothing() {
        val messages = Collector(vm.watermarkStatus)
        vm.addWatermark("X", "w")
        Thread.sleep(200)
        assertTrue(messages.items.isEmpty())
    }

    @Test
    fun addWatermark_writesThePagesWithTheMarkAndClearsTheFile() {
        val source = application.pdf("a.pdf", 595f, 595f)
        vm.setFileUri(source.uri())
        val messages = Collector(vm.watermarkStatus)
        vm.addWatermark("CONFIDENTIAL", "marked")
        waitUntil { messages.items.isNotEmpty() }

        assertEquals(MessageType.Success, messages.items.first().type)
        assertEquals(listOf(595f, 595f), out("marked.pdf").widths())
        assertTrue(out("marked.pdf").length() > source.length())
        assertNull(vm.pdfFileUri.value)
    }

    @Test
    fun addWatermark_reportsAnErrorWhenTheFileIsNotAPdf() {
        vm.setFileUri(out("bad.pdf").also { it.writeText("not a pdf") }.uri())
        val messages = Collector(vm.watermarkStatus)
        vm.addWatermark("X", "marked")
        waitUntil { messages.items.isNotEmpty() }
        assertEquals(MessageType.Error, messages.items.first().type)
    }

    @Test
    fun addWatermark_reportsAnErrorWhenTheSourceIsGone() {
        vm.setFileUri(out("missing.pdf").uri())
        val messages = Collector(vm.watermarkStatus)
        vm.addWatermark("X", "marked")
        waitUntil { messages.items.isNotEmpty() }
        assertEquals(MessageType.Error, messages.items.first().type)
    }
}
