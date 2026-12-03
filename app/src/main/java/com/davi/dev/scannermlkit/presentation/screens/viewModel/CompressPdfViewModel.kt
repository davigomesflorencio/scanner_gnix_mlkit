package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.domain.enums.CompressionLevel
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

class CompressPdfViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val _selectedPdfUri = MutableStateFlow<Uri?>(null)
    val selectedPdfUri: StateFlow<Uri?> = _selectedPdfUri

    private val _status = MutableSharedFlow<UiMessage>()
    val status: SharedFlow<UiMessage> = _status

    private val _compressionLevel = MutableStateFlow(CompressionLevel.MEDIUM)
    val compressionLevel: StateFlow<CompressionLevel> = _compressionLevel

    fun selectPdf(uri: Uri) {
        _selectedPdfUri.value = uri
    }

    fun setCompressionLevel(level: CompressionLevel) {
        _compressionLevel.value = level
    }

    fun compressPdf(fileName: String) {
        val uri = _selectedPdfUri.value ?: return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>().applicationContext
                val outputDir = context.filesDir
                val outputFileName = if (fileName.endsWith(".pdf")) fileName else "$fileName.pdf"
                val outputFile = File(outputDir, "compressed_$outputFileName")

                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    writePdf(outputFile) {
                        PdfManager.compressPdf(inputStream, it, _compressionLevel.value.level)
                        true
                    }
                    _status.emit(UiMessage(getApplication<Application>().getString(R.string.pdf_compressed, outputFile.name), MessageType.Success))
                    _selectedPdfUri.value = null
                } ?: run {
                    _status.emit(UiMessage(getApplication<Application>().getString(R.string.could_not_open_file), MessageType.Error))
                }
            } catch (e: Exception) {
                _status.emit(UiMessage(getApplication<Application>().getString(R.string.error_compressing_pdf, e.message), MessageType.Error))
            }
        }
    }
}
