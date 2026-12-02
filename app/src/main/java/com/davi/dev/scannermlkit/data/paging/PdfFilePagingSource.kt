package com.davi.dev.scannermlkit.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import java.io.File

/**
 * Pages the PDFs of [dir], newest first. The directory is listed once per instance;
 * only the files of the requested page are handed to the UI.
 * shortcut: lists the whole directory on first load, switch to an indexed store if it grows to thousands of files.
 */
class PdfFilePagingSource(
    private val dir: File,
) : PagingSource<Int, File>() {
    private val sorted by lazy {
        dir
            .listFiles { file -> file.extension.equals("pdf", ignoreCase = true) }
            .orEmpty()
            .sortedByDescending { it.lastModified() }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, File> {
        val offset = params.key ?: 0
        val page = sorted.drop(offset).take(params.loadSize)
        return LoadResult.Page(
            data = page,
            prevKey = if (offset == 0) null else maxOf(0, offset - params.loadSize),
            nextKey = if (offset + page.size >= sorted.size) null else offset + page.size,
        )
    }

    override fun getRefreshKey(state: PagingState<Int, File>): Int? = state.anchorPosition?.let { (it - state.config.initialLoadSize / 2).coerceAtLeast(0) }
}
