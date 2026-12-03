package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.domain.pdf.PdfManager
import com.davi.dev.scannermlkit.domain.pdf.writePdf
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.presentation.components.feedback.UiMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.InputStream

class MergeDocumentViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val _pdfFilesUri = MutableStateFlow<List<Uri>>(emptyList())
    val pdfFilesUri: StateFlow<List<Uri>> = _pdfFilesUri

    private val _mergeStatus = MutableSharedFlow<UiMessage>()
    val mergeStatus: SharedFlow<UiMessage> = _mergeStatus

    fun addFileUri(uri: Uri) {
        if (uri !in _pdfFilesUri.value) _pdfFilesUri.value += uri
    }

    fun removeFileUri(uri: Uri) {
        _pdfFilesUri.value -= uri
    }

    fun mergePdf(fileName: String) {
        val uris = _pdfFilesUri.value
        if (uris.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>().applicationContext
            val outputDir = context.filesDir
            val outputFile = File(outputDir, "$fileName.pdf")
            val inputStreams = mutableListOf<InputStream>()
            try {
                // opening can fail when a picked file was deleted or moved, so it has to be inside the try
                uris.mapNotNullTo(inputStreams) { uri -> context.contentResolver.openInputStream(uri) }
                if (inputStreams.isNotEmpty()) {
                    writePdf(outputFile) {
                        PdfManager.mergePdfs(inputStreams, it)
                        true
                    }
                    _mergeStatus.emit(UiMessage(getApplication<Application>().getString(R.string.pdf_created_in, outputFile.name), MessageType.Success))
                } else {
                    _mergeStatus.emit(UiMessage(getApplication<Application>().getString(R.string.no_file_could_be_opened), MessageType.Error))
                }
                cleanPdfs()
            } catch (e: Exception) {
                _mergeStatus.emit(UiMessage(getApplication<Application>().getString(R.string.error_merging_pdfs, e.message), MessageType.Error))
            } finally {
                inputStreams.forEach { runCatching { it.close() } }
            }
        }
    }

    fun cleanPdfs() {
        _pdfFilesUri.value = emptyList()
    }
}
