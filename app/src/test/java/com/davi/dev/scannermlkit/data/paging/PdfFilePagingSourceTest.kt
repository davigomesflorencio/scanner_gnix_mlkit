package com.davi.dev.scannermlkit.data.paging

import androidx.paging.PagingSource.LoadParams
import androidx.paging.PagingSource.LoadResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PdfFilePagingSourceTest {
    @get:Rule
    val dir = TemporaryFolder()

    private fun file(name: String, modified: Long) = dir.newFile(name).also { it.setLastModified(modified) }

    private fun load(key: Int?, size: Int): LoadResult.Page<Int, File> = runBlocking { PdfFilePagingSource(dir.root).load(LoadParams.Refresh(key, size, false)) } as LoadResult.Page

    @Test
    fun loadsNewestFirstAndIgnoresOtherFiles() {
        file("old.pdf", 1_000)
        file("new.PDF", 3_000)
        file("middle.pdf", 2_000)
        file("notes.txt", 4_000)
        assertEquals(listOf("new.PDF", "middle.pdf", "old.pdf"), load(null, 10).data.map { it.name })
    }

    @Test
    fun pagesThroughTheListWithOffsetKeys() {
        (1..5).forEach { file("f$it.pdf", it * 1_000L) }
        val first = load(null, 2)
        assertEquals(listOf("f5.pdf", "f4.pdf"), first.data.map { it.name })
        assertNull(first.prevKey)
        assertEquals(2, first.nextKey)

        val second = load(2, 2)
        assertEquals(listOf("f3.pdf", "f2.pdf"), second.data.map { it.name })
        assertEquals(0, second.prevKey)
        assertEquals(4, second.nextKey)

        val last = load(4, 2)
        assertEquals(listOf("f1.pdf"), last.data.map { it.name })
        assertNull(last.nextKey)
    }

    @Test
    fun emptyDirectoryHasNoNextPage() {
        val page = load(null, 5)
        assertEquals(emptyList<File>(), page.data)
        assertNull(page.nextKey)
    }
}
