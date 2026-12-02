package com.davi.dev.scannermlkit.domain.pdf

import com.itextpdf.kernel.geom.PageSize
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfReader
import com.itextpdf.kernel.pdf.PdfWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class PdfManagerTest {
    // each page gets a distinct width, so page order can be checked after merge/split
    private fun pdf(vararg widths: Float): ByteArray {
        val out = ByteArrayOutputStream()
        PdfDocument(PdfWriter(out)).use { doc -> widths.forEach { doc.addNewPage(PageSize(it, 200f)) } }
        return out.toByteArray()
    }

    private fun widths(bytes: ByteArray): List<Float> = PdfDocument(PdfReader(ByteArrayInputStream(bytes))).use { d -> (1..d.numberOfPages).map { d.getPage(it).pageSize.width } }

    private fun run(block: (ByteArrayOutputStream) -> Unit): ByteArray = ByteArrayOutputStream().also(block).toByteArray()

    @Test
    fun getPageCount_countsPages() {
        assertEquals(3, PdfManager.getPageCount(ByteArrayInputStream(pdf(100f, 200f, 300f))))
    }

    @Test
    fun mergePdfs_keepsTheGivenOrder() {
        val merged = run { PdfManager.mergePdfs(listOf(ByteArrayInputStream(pdf(100f, 200f)), ByteArrayInputStream(pdf(300f))), it) }
        assertEquals(listOf(100f, 200f, 300f), widths(merged))
    }

    @Test
    fun splitPdf_keepsOnlyTheRequestedRange() {
        val split = run { PdfManager.splitPdf(ByteArrayInputStream(pdf(100f, 200f, 300f, 400f, 500f)), it, 2, 4) }
        assertEquals(listOf(200f, 300f, 400f), widths(split))
    }

    @Test
    fun protectPdf_encryptsAndDecryptNeedsTheRightPassword() {
        val source = pdf(100f, 200f)
        // the app uses the same password for user and owner; decrypting needs the owner password
        val protected = run { assertTrue(PdfManager.protectPdf(ByteArrayInputStream(source), it, "secret", "secret")) }
        assertFalse(PdfManager.isPdfEncrypted(ByteArrayInputStream(source)))
        assertTrue(PdfManager.isPdfEncrypted(ByteArrayInputStream(protected)))

        val wrong = ByteArrayOutputStream()
        assertFalse(PdfManager.decryptPdf(ByteArrayInputStream(protected), wrong, "nope"))

        val decrypted = run { assertTrue(PdfManager.decryptPdf(ByteArrayInputStream(protected), it, "secret")) }
        assertFalse(PdfManager.isPdfEncrypted(ByteArrayInputStream(decrypted)))
        assertEquals(listOf(100f, 200f), widths(decrypted))
    }

    @Test
    fun protectPdf_returnsFalseForInvalidInput() {
        assertFalse(PdfManager.protectPdf(ByteArrayInputStream("not a pdf".toByteArray()), ByteArrayOutputStream(), "u", "o"))
    }

    @Test
    fun isPdfEncrypted_isFalseForInvalidInput() {
        assertFalse(PdfManager.isPdfEncrypted(ByteArrayInputStream("not a pdf".toByteArray())))
    }

    @Test
    fun compressPdf_producesAReadableDocumentWithTheSamePages() {
        val compressed = run { PdfManager.compressPdf(ByteArrayInputStream(pdf(100f, 200f)), it, 9) }
        assertEquals(listOf(100f, 200f), widths(compressed))
    }

    @Test
    fun addWatermark_keepsThePagesAndAddsContent() {
        val source = pdf(595f, 595f)
        val marked = run { assertTrue(PdfManager.addWatermark(ByteArrayInputStream(source), it, "CONFIDENTIAL")) }
        assertEquals(listOf(595f, 595f), widths(marked))
        assertTrue(marked.size > source.size)
    }

    @Test
    fun addWatermark_returnsFalseForInvalidInput() {
        assertFalse(PdfManager.addWatermark(ByteArrayInputStream("not a pdf".toByteArray()), ByteArrayOutputStream(), "x"))
    }
}
