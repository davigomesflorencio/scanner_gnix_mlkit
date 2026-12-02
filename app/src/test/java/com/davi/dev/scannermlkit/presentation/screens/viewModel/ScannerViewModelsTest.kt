package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Activity
import android.graphics.Rect
import android.net.Uri
import com.davi.dev.scannermlkit.app
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ScannerViewModelsTest {
    @Test
    fun qrCode_keepsTheDataAndClearingTheDetectionOnlyDropsTheBox() {
        val vm = ScannerQrCodeViewModel(app())
        val box = Rect(1, 2, 3, 4)
        vm.onQrCodeScanned("https://example.com", box, 640, 480)

        assertEquals("https://example.com", vm.qrCodeData.value)
        assertEquals(box, vm.barcodeBoundingBox.value)
        assertEquals(640 to 480, vm.imageDimensions.value)

        vm.clearDetection()

        assertNull(vm.barcodeBoundingBox.value)
        assertEquals("https://example.com", vm.qrCodeData.value)
    }

    @Test
    fun document_setUriAndCleanScan() {
        val vm = ScannerDocumentViewModel(app())
        val uri = Uri.parse("content://scan/1")
        vm.setUri(uri)
        assertEquals(uri, vm.documentUri.value)
        vm.setUri(null)
        assertNull(vm.documentUri.value)
        vm.cleanScan()
        assertNull(vm.pdfFile.value)
    }

    @Test
    fun document_aCancelledScanProducesNoFile() {
        val application = app()
        val vm = ScannerDocumentViewModel(application)
        vm.handleScanResult(Activity.RESULT_CANCELED, null)
        assertNull(vm.pdfFile.value)
        assertEquals(0, application.filesDir.listFiles { f: File -> f.name.startsWith("scan_") }?.size ?: 0)
    }

    @Test
    fun document_clearErrorMessage() {
        val vm = ScannerDocumentViewModel(app())
        vm.clearErrorMessage()
        assertNull(vm.errorMessage.value)
    }
}
