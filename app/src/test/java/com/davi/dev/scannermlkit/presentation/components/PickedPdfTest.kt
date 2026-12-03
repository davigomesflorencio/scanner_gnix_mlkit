package com.davi.dev.scannermlkit.presentation.components

import android.net.Uri
import com.davi.dev.scannermlkit.app
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class PickedPdfTest {
    @Test
    fun aContentUriKeepsItsOwnNameWhileTheCopyStaysInTheCache() {
        val application = app()
        val uri = Uri.parse("content://docs/report.pdf")
        shadowOf(application.contentResolver).registerInputStream(uri, "data".byteInputStream())

        val (copy, name) = pickedPdf(application, uri)!!

        assertEquals("report.pdf", name)
        assertEquals(application.cacheDir, copy.parentFile)
        assertEquals("data", copy.readText())
    }
}
