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
class SplitPdfViewModelTest {
    private val application = app()
    private lateinit var vm: SplitPdfViewModel
    private fun out(name: String) = File(application.filesDir, name)
    private fun missing(): Uri = out("missing.pdf").uri()

    @Before
    fun setUp() {
        application.clearPdfs()
        vm = SplitPdfViewModel(application)
    }

    @After
    fun tearDown() = application.clearPdfs()

    @Test
    fun selectPdf_loadsThePageCount() {
        vm.selectPdf(application.pdf("a.pdf", 100f, 200f, 300f).uri())
        waitUntil { vm.pageCount.value == 3 }
    }

    @Test
    fun selectPdf_withAnInvalidFileResetsThePageCountAndReportsTheError() {
        val messages = Collector(vm.splitStatus)
        vm.selectPdf(out("bad.pdf").also { it.writeText("not a pdf") }.uri())
        waitUntil { messages.items.isNotEmpty() }
        assertEquals(MessageType.Error, messages.items.first().type)
        assertEquals(0, vm.pageCount.value)
    }

    @Test
    fun splitPdf_withoutASelectedFileDoesNothing() {
        val messages = Collector(vm.splitStatus)
        vm.splitPdf("out", 1, 1)
        Thread.sleep(200)
        assertTrue(messages.items.isEmpty())
    }

    @Test
    fun splitPdf_writesOnlyTheRequestedPagesAndAddsTheExtension() {
        vm.selectPdf(application.pdf("a.pdf", 100f, 200f, 300f, 400f).uri())
        val messages = Collector(vm.splitStatus)
        vm.splitPdf("part", 2, 3)
        waitUntil { messages.items.isNotEmpty() }
        assertEquals(MessageType.Success, messages.items.first().type)
        assertEquals(listOf(200f, 300f), out("part.pdf").widths())
    }

    @Test
    fun splitPdf_keepsAnExistingPdfExtension() {
        vm.selectPdf(application.pdf("a.pdf", 100f, 200f).uri())
        val messages = Collector(vm.splitStatus)
        vm.splitPdf("part.pdf", 1, 1)
        waitUntil { messages.items.isNotEmpty() }
        assertTrue(out("part.pdf").exists())
        assertFalse(out("part.pdf.pdf").exists())
    }

    @Test
    fun splitPdf_reportsAnErrorWhenTheSourceIsGone() {
        vm.selectPdf(missing())
        val messages = Collector(vm.splitStatus)
        vm.splitPdf("part", 1, 1)
        waitUntil { messages.items.isNotEmpty() }
        assertEquals(MessageType.Error, messages.items.last().type)
    }
}
