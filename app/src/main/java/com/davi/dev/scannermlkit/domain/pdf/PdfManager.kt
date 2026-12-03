package com.davi.dev.scannermlkit.domain.pdf

import android.util.Log
import com.itextpdf.kernel.colors.ColorConstants
import com.itextpdf.kernel.exceptions.BadPasswordException
import com.itextpdf.kernel.font.PdfFontFactory
import com.itextpdf.kernel.pdf.EncryptionConstants
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfReader
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.kernel.pdf.ReaderProperties
import com.itextpdf.kernel.pdf.StampingProperties
import com.itextpdf.kernel.pdf.WriterProperties
import com.itextpdf.kernel.pdf.extgstate.PdfExtGState
import com.itextpdf.layout.Canvas
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.VerticalAlignment
import java.io.InputStream
import java.io.OutputStream
import kotlin.math.hypot
import kotlin.math.sqrt

object PdfManager {
    fun mergePdfs(
        inputStreams: List<InputStream>,
        outputStream: OutputStream,
    ) {
        val writer = PdfWriter(outputStream)
        val pdfDoc = PdfDocument(writer)
        val document = Document(pdfDoc)
        try {
            for (inputStream in inputStreams) {
                val reader = PdfReader(inputStream)
                val sourcePdf = PdfDocument(reader)
                sourcePdf.copyPagesTo(1, sourcePdf.numberOfPages, pdfDoc)
                sourcePdf.close() // closes reader and inputStream internally
            }
        } finally {
            document.close() // closes pdfDoc and writer internally
        }
    }

    fun splitPdf(
        inputStream: InputStream,
        outputStream: OutputStream,
        startPage: Int,
        endPage: Int,
    ) {
        val reader = PdfReader(inputStream)
        val sourcePdf = PdfDocument(reader)
        val writer = PdfWriter(outputStream)
        val newPdfDoc = PdfDocument(writer)

        sourcePdf.copyPagesTo(startPage, endPage, newPdfDoc)

        newPdfDoc.close()
        sourcePdf.close()
        inputStream.close()
        outputStream.close()
    }

    fun getPageCount(inputStream: InputStream): Int {
        val reader = PdfReader(inputStream)
        val pdfDoc = PdfDocument(reader)
        val count = pdfDoc.numberOfPages
        pdfDoc.close()
        inputStream.close()
        return count
    }

    fun protectPdf(
        inputStream: InputStream,
        outputStream: OutputStream,
        userPass: String,
        ownerPass: String,
    ): Boolean = try {
        val reader = PdfReader(inputStream)
        val props =
            WriterProperties()
                .setStandardEncryption(
                    userPass.toByteArray(),
                    ownerPass.toByteArray(),
                    EncryptionConstants.ALLOW_PRINTING,
                    EncryptionConstants.ENCRYPTION_AES_256,
                )

        val writer = PdfWriter(outputStream, props)
        val pdfDoc = PdfDocument(reader, writer, StampingProperties())
        pdfDoc.close()
        Log.d("PdfManager", "PDF protected successfully!")
        true
    } catch (e: Exception) {
        Log.e("PdfManager", "PDF protected failed!", e)
        false
    }

    fun compressPdf(
        inputStream: InputStream,
        outputStream: OutputStream,
        compressionLevel: Int,
    ) {
        val reader = PdfReader(inputStream)
        val writerProperties =
            WriterProperties()
                .setCompressionLevel(compressionLevel)
                .setFullCompressionMode(true)
        val writer = PdfWriter(outputStream, writerProperties)
        try {
            PdfDocument(reader, writer).close() // closes reader, writer, and streams internally
        } catch (e: Exception) {
            runCatching { reader.close() }
            runCatching { writer.close() }
            throw e
        }
    }

    fun isPdfEncrypted(inputStream: InputStream): Boolean = try {
        val reader = PdfReader(inputStream)
        reader.use { reader ->
            PdfDocument(reader).use { pdfDoc ->
                when {
                    reader.isEncrypted -> true
                    else -> false
                }
            }
        }
    } catch (e: BadPasswordException) {
        Log.d("PdfManager", "isPdfEncrypted: true (BadPasswordException)")
        true
    } catch (e: Exception) {
        Log.e("PdfManager", "isPdfEncrypted error", e)
        false
    }

    fun decryptPdf(
        inputStream: InputStream,
        outputStream: OutputStream,
        password: String,
    ): Boolean = try {
        val readerProperties = ReaderProperties().setPassword(password.toByteArray())
        val reader = PdfReader(inputStream, readerProperties)
        val writer = PdfWriter(outputStream)
        val pdfDoc = PdfDocument(reader, writer, StampingProperties())
        pdfDoc.close()
        true
    } catch (e: Exception) {
        Log.e("PdfManager", "decryptPdf error", e)
        false
    }

    /**
     * Stamps [text] diagonally on every page: one centered mark, or a spaced pattern when [tiled].
     * The font size follows the page and the text length, so a long text no longer overflows the page.
     */
    fun addWatermark(
        inputStream: InputStream,
        outputStream: OutputStream,
        text: String,
        tiled: Boolean = true,
    ): Boolean = try {
        val reader = PdfReader(inputStream)
        val writer = PdfWriter(outputStream)
        val pdfDoc = PdfDocument(reader, writer)

        val font = PdfFontFactory.createFont()
        val gs1 = PdfExtGState().setFillOpacity(WATERMARK_OPACITY)

        for (i in 1..pdfDoc.numberOfPages) {
            val page = pdfDoc.getPage(i)
            val pageSize = page.pageSize
            val fontSize = watermarkFontSize(font.getWidth(text, 1f), pageSize.width, pageSize.height, tiled)

            // Usar PdfCanvas diretamente para manipular o estado gráfico e as camadas do PDF
            val pdfCanvas =
                com.itextpdf.kernel.pdf.canvas.PdfCanvas(
                    page.newContentStreamAfter(),
                    page.resources,
                    pdfDoc,
                )

            // Canvas de layout do iText7 para facilitar o posicionamento do texto
            val canvas = Canvas(pdfCanvas, pageSize)
            canvas.setProperty(com.itextpdf.layout.properties.Property.FONT, font)
            canvas.setFontColor(ColorConstants.GRAY)
            canvas.setFontSize(fontSize)

            pdfCanvas.setExtGState(gs1)

            val p = Paragraph(text)
            val textWidth = font.getWidth(text, fontSize)
            for ((x, y) in watermarkPositions(pageSize.width, pageSize.height, textWidth, fontSize, tiled)) {
                canvas.showTextAligned(
                    p,
                    x,
                    y,
                    i,
                    TextAlignment.CENTER,
                    VerticalAlignment.MIDDLE,
                    Math.toRadians(45.0).toFloat(),
                )
            }
            canvas.close()
        }
        pdfDoc.close()
        true
    } catch (e: Exception) {
        Log.e("PdfManager", "addWatermark error", e)
        false
    }

    private const val WATERMARK_OPACITY = 0.3f

    internal fun watermarkFontSize(
        widthAtSize1: Float,
        pageWidth: Float,
        pageHeight: Float,
        tiled: Boolean,
    ): Float {
        val target = if (tiled) minOf(pageWidth, pageHeight) * 0.4f else hypot(pageWidth, pageHeight) * 0.6f
        val range = if (tiled) 12f..40f else 24f..120f
        return (target / widthAtSize1.coerceAtLeast(1f)).coerceIn(range)
    }

    /** Centers of the marks, laid out along the 45 degree text direction with a gap of half a text width between repetitions. */
    internal fun watermarkPositions(
        pageWidth: Float,
        pageHeight: Float,
        textWidth: Float,
        fontSize: Float,
        tiled: Boolean,
    ): List<Pair<Float, Float>> {
        val cx = pageWidth / 2
        val cy = pageHeight / 2
        if (!tiled) return listOf(cx to cy)

        val stepU = textWidth * 1.5f
        val stepV = fontSize * 4f
        val reach = hypot(pageWidth, pageHeight) / 2 + textWidth
        val dir = (sqrt(2.0) / 2).toFloat()
        val points = mutableListOf<Pair<Float, Float>>()
        val rows = (reach / stepV).toInt() + 1
        val cols = (reach / stepU).toInt() + 1
        for (j in -rows..rows) {
            val shift = if (j % 2 == 0) 0f else stepU / 2
            for (k in -cols..cols) {
                val u = k * stepU + shift
                val v = j * stepV
                val x = cx + (u - v) * dir
                val y = cy + (u + v) * dir
                if (x in 0f..pageWidth && y in 0f..pageHeight) points += x to y
            }
        }
        return points
    }
}
