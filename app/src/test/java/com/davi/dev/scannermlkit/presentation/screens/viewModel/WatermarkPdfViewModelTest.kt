package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.net.Uri
import com.davi.dev.scannermlkit.Collector
import com.davi.dev.scannermlkit.FakeUsageRepository
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.clearPdfs
import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.model.UseCheck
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
    private val usage = FakeUsageRepository()
    private lateinit var vm: WatermarkPdfViewModel
    private fun out(name: String) = File(application.filesDir, name)

    @Before
    fun setUp() {
        application.clearPdfs()
        vm = WatermarkPdfViewModel(application, usage)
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

    @Test
    fun addWatermark_spendsOneFreeUseOnSuccess() {
        vm.setFileUri(application.pdf("a.pdf", 595f).uri())
        val messages = Collector(vm.watermarkStatus)
        vm.addWatermark("X", "marked")
        waitUntil { messages.items.isNotEmpty() }
        assertEquals(listOf(Feature.WATERMARK), usage.registered)
    }

    @Test
    fun addWatermark_doesNotSpendAUseWhenItFails() {
        vm.setFileUri(out("bad.pdf").also { it.writeText("not a pdf") }.uri())
        val messages = Collector(vm.watermarkStatus)
        vm.addWatermark("X", "marked")
        waitUntil { messages.items.isNotEmpty() }
        assertTrue(usage.registered.isEmpty())
        assertFalse(out("marked.pdf").exists())
    }

    @Test
    fun addWatermark_isBlockedWhenTheFreeUsesAreOver() {
        val blocked = FakeUsageRepository(mapOf(Feature.WATERMARK to Feature.WATERMARK.freeUses))
        val limitedVm = WatermarkPdfViewModel(application, blocked)
        limitedVm.setFileUri(application.pdf("a.pdf", 595f).uri())
        val limit = Collector(limitedVm.blocked)
        val messages = Collector(limitedVm.watermarkStatus)
        limitedVm.addWatermark("X", "marked")
        waitUntil { limit.items.isNotEmpty() }
        assertEquals(UseCheck.LIMIT_REACHED, limit.items.first())
        Thread.sleep(200)
        assertFalse(out("marked.pdf").exists())
        assertTrue(messages.items.isEmpty())
        assertTrue(blocked.registered.isEmpty())
    }

    @Test
    fun addWatermark_asksForGoogleLoginWhenNobodyIsSignedInWithGoogle() {
        val loggedOut = FakeUsageRepository(signedInWithGoogle = false)
        val loggedOutVm = WatermarkPdfViewModel(application, loggedOut)
        loggedOutVm.setFileUri(application.pdf("a.pdf", 595f).uri())
        val blocked = Collector(loggedOutVm.blocked)
        loggedOutVm.addWatermark("X", "marked")
        waitUntil { blocked.items.isNotEmpty() }
        assertEquals(UseCheck.LOGIN_REQUIRED, blocked.items.first())
        assertFalse(out("marked.pdf").exists())
        assertTrue(loggedOut.registered.isEmpty())
    }

    @Test
    fun theSecondFreeUseWorksAndTheThirdIsBlocked() {
        val source = application.pdf("a.pdf", 595f)
        val messages = Collector(vm.watermarkStatus)
        val limit = Collector(vm.blocked)
        repeat(Feature.WATERMARK.freeUses) { n ->
            vm.setFileUri(source.uri())
            vm.addWatermark("X", "marked$n")
            waitUntil { messages.items.size == n + 1 }
        }
        vm.setFileUri(source.uri())
        vm.addWatermark("X", "marked-over")
        waitUntil { limit.items.isNotEmpty() }
        assertFalse(out("marked-over.pdf").exists())
        assertEquals(Feature.WATERMARK.freeUses, usage.registered.size)
    }
}
