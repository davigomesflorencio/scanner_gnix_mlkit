package com.davi.dev.scannermlkit.domain.pdf

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.domain.model.SignatureData
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class PdfBoxManagerTest {
    @get:Rule
    val dir = TemporaryFolder()

    @Test
    fun saveWithPdfBox_returnsErrorForInvalidViewSize() {
        val pdf = dir.newFile("test.pdf")
        val result = PdfBoxManager.saveWithPdfBox(app(), pdf, emptyList(), Size.Zero)
        assertTrue(result is PdfSaveResult.Error)
    }

    @Test
    fun saveWithPdfBox_returnsErrorWhenOriginalFileDoesNotExist() {
        val missing = File(dir.root, "missing.pdf")
        val result = PdfBoxManager.saveWithPdfBox(app(), missing, emptyList(), Size(400f, 600f))
        assertTrue(result is PdfSaveResult.Error)
    }

    @Test
    fun saveWithPdfBox_writesSignatureOntoValidPdf() {
        val pdf = dir.newFile("valid.pdf")
        PdfDocument(PdfWriter(pdf)).use { doc ->
            Document(doc).use { layout ->
                layout.add(Paragraph("Sample"))
            }
        }
        val path =
            Path().apply {
                moveTo(10f, 10f)
                lineTo(100f, 80f)
            }
        val signature =
            SignatureData(
                path = path,
                width = 90f,
                height = 70f,
                scale = 1f,
                offsetX = 20f,
                offsetY = 20f,
                color = Color.Black,
            )

        val result = PdfBoxManager.saveWithPdfBox(app(), pdf, listOf(signature), Size(400f, 600f))
        assertTrue(result is PdfSaveResult.Success)
    }
}
