package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import com.davi.dev.scannermlkit.data.paging.PdfFilePagingSource

class HistoryViewModel(
    application: Application,
) : AndroidViewModel(application) {
    val documents =
        Pager(PagingConfig(pageSize = PAGE_SIZE, initialLoadSize = PAGE_SIZE, prefetchDistance = PREFETCH, enablePlaceholders = false)) {
            PdfFilePagingSource(application.filesDir)
        }.flow.cachedIn(viewModelScope)

    private companion object {
        const val PAGE_SIZE = 20
        const val PREFETCH = 5
    }
}
