package com.davi.dev.scannermlkit.domain.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class WritePdfTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun out() = File(folder.root, "out.pdf")

    @Test
    fun keepsTheFileOnSuccess() {
        writePdf(out()) {
            it.write(1)
            true
        }
        assertEquals(1L, out().length())
    }

    @Test
    fun deletesThePartialFileWhenTheWriteReportsFailure() {
        writePdf(out()) {
            it.write(1)
            false
        }
        assertFalse(out().exists())
    }

    @Test
    fun deletesThePartialFileWhenTheWriteThrows() {
        assertThrows(IOException::class.java) { writePdf(out()) { throw IOException("boom") } }
        assertFalse(out().exists())
    }
}
