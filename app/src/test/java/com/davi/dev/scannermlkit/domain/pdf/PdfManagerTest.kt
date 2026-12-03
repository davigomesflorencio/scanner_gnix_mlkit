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

    private fun output(block: (ByteArrayOutputStream) -> Unit): ByteArray = ByteArrayOutputStream().also(block).toByteArray()

    @Test
    fun getPageCount_countsPages() {
        assertEquals(3, PdfManager.getPageCount(ByteArrayInputStream(pdf(100f, 200f, 300f))))
    }

    @Test
    fun mergePdfs_keepsTheGivenOrder() {
        val merged = output { PdfManager.mergePdfs(listOf(ByteArrayInputStream(pdf(100f, 200f)), ByteArrayInputStream(pdf(300f))), it) }
        assertEquals(listOf(100f, 200f, 300f), widths(merged))
    }

    @Test
    fun splitPdf_keepsOnlyTheRequestedRange() {
        val split = output { PdfManager.splitPdf(ByteArrayInputStream(pdf(100f, 200f, 300f, 400f, 500f)), it, 2, 4) }
        assertEquals(listOf(200f, 300f, 400f), widths(split))
    }

    @Test
    fun protectPdf_encryptsAndDecryptNeedsTheRightPassword() {
        val source = pdf(100f, 200f)
        // the app uses the same password for user and owner; decrypting needs the owner password
        val protected = output { assertTrue(PdfManager.protectPdf(ByteArrayInputStream(source), it, "secret", "secret")) }
        assertFalse(PdfManager.isPdfEncrypted(ByteArrayInputStream(source)))
        assertTrue(PdfManager.isPdfEncrypted(ByteArrayInputStream(protected)))

        val wrong = ByteArrayOutputStream()
        assertFalse(PdfManager.decryptPdf(ByteArrayInputStream(protected), wrong, "nope"))

        val decrypted = output { assertTrue(PdfManager.decryptPdf(ByteArrayInputStream(protected), it, "secret")) }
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
        val compressed = output { PdfManager.compressPdf(ByteArrayInputStream(pdf(100f, 200f)), it, 9) }
        assertEquals(listOf(100f, 200f), widths(compressed))
    }

    @Test
    fun addWatermark_keepsThePagesAndAddsContent() {
        val source = pdf(595f, 595f)
        val marked = output { assertTrue(PdfManager.addWatermark(ByteArrayInputStream(source), it, "CONFIDENTIAL")) }
        assertEquals(listOf(595f, 595f), widths(marked))
        assertTrue(marked.size > source.size)
    }

    @Test
    fun addWatermark_returnsFalseForInvalidInput() {
        assertFalse(PdfManager.addWatermark(ByteArrayInputStream("not a pdf".toByteArray()), ByteArrayOutputStream(), "x"))
    }

    @Test
    fun watermarkFontSize_isNowMuchSmallerThanTheOldFixed60() {
        val widthAtSize1 = 7.5f // roughly "CONFIDENTIAL" in Helvetica
        val tiled = PdfManager.watermarkFontSize(widthAtSize1, 595f, 842f, tiled = true)
        assertTrue("tiled font $tiled", tiled in 12f..40f)
        val single = PdfManager.watermarkFontSize(widthAtSize1, 595f, 842f, tiled = false)
        assertTrue("single font $single", single in 24f..120f)
        assertTrue(single > tiled)
    }

    @Test
    fun watermarkFontSize_shrinksForALongText() {
        val short = PdfManager.watermarkFontSize(5f, 595f, 842f, tiled = true)
        val long = PdfManager.watermarkFontSize(30f, 595f, 842f, tiled = true)
        assertTrue(long < short)
    }

    @Test
    fun watermarkPositions_single_isOneCenteredMark() {
        assertEquals(listOf(297.5f to 421f), PdfManager.watermarkPositions(595f, 842f, 200f, 30f, tiled = false))
    }

    @Test
    fun watermarkPositions_tiled_staysOnThePageAndNeverTouches() {
        val textWidth = 220f
        val fontSize = 30f
        val points = PdfManager.watermarkPositions(595f, 842f, textWidth, fontSize, tiled = true)
        assertTrue("count ${points.size}", points.size in 4..40) // the old grid drew ~150 per page
        assertTrue(points.all { (x, y) -> x in 0f..595f && y in 0f..842f })
        val d = 0.70710678f
        for (a in points.indices) {
            for (b in a + 1 until points.size) {
                val dx = points[b].first - points[a].first
                val dy = points[b].second - points[a].second
                val along = Math.abs((dx + dy) * d) // distance along the text direction
                val across = Math.abs((dy - dx) * d)
                // Two rotated boxes (textWidth x fontSize) cannot overlap if they are apart along or across the text.
                assertTrue("marks $a and $b touch", along >= textWidth * 1.2f || across >= fontSize * 2f)
            }
        }
    }

    @Test
    fun addWatermark_singleMarkAddsLessThanTheTiledPattern() {
        val source = pdf(595f, 842f)
        val tiled = output { assertTrue(PdfManager.addWatermark(ByteArrayInputStream(source), it, "CONFIDENTIAL", tiled = true)) }
        val single = output { assertTrue(PdfManager.addWatermark(ByteArrayInputStream(source), it, "CONFIDENTIAL", tiled = false)) }
        assertTrue(single.size < tiled.size)
    }
}
