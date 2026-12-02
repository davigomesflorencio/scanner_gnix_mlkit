package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.net.Uri
import com.davi.dev.scannermlkit.Collector
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.clearPdfs
import com.davi.dev.scannermlkit.domain.enums.CompressionLevel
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
class CompressPdfViewModelTest {
    private val application = app()
    private lateinit var vm: CompressPdfViewModel
    private fun outputs() = application.filesDir.listFiles { f -> f.name.startsWith("compressed_") }.orEmpty().toList()

    @Before
    fun setUp() {
        application.clearPdfs()
        vm = CompressPdfViewModel(application)
    }

    @After
    fun tearDown() = application.clearPdfs()

    @Test
    fun theDefaultLevelIsMediumAndCanBeChanged() {
        assertEquals(CompressionLevel.MEDIUM, vm.compressionLevel.value)
        vm.setCompressionLevel(CompressionLevel.HIGH)
        assertEquals(CompressionLevel.HIGH, vm.compressionLevel.value)
    }

    @Test
    fun compressPdf_withoutASelectedFileDoesNothing() {
        val messages = Collector(vm.status)
        vm.compressPdf("c.pdf")
        Thread.sleep(200)
        assertTrue(messages.items.isEmpty())
        assertTrue(outputs().isEmpty())
    }

    @Test
    fun compressPdf_writesAReadableFileWithTheSamePagesAndClearsTheSelection() {
        vm.selectPdf(application.pdf("a.pdf", 100f, 200f).uri())
        val messages = Collector(vm.status)
        vm.compressPdf("c.pdf")
        waitUntil { messages.items.isNotEmpty() }

        assertEquals(MessageType.Success, messages.items.first().type)
        assertEquals(listOf(100f, 200f), outputs().single().widths())
        assertNull(vm.selectedPdfUri.value)
    }

    @Test
    fun compressPdf_reportsAnErrorWhenTheSourceIsGone() {
        vm.selectPdf(File(application.filesDir, "missing.pdf").uri())
        val messages = Collector(vm.status)
        vm.compressPdf("c.pdf")
        waitUntil { messages.items.isNotEmpty() }
        assertEquals(MessageType.Error, messages.items.first().type)
    }
}
