package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.domain.pdf.PdfManager
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.presentation.components.feedback.UiMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class ProtectPdfViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val _selectedPdfUri = MutableStateFlow<Uri?>(null)
    val selectedPdfUri: StateFlow<Uri?> = _selectedPdfUri

    private val _splitStatus = MutableSharedFlow<UiMessage>()
    val splitStatus: SharedFlow<UiMessage> = _splitStatus

    fun selectPdf(uri: Uri) {
        _selectedPdfUri.value = uri
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>().applicationContext
                context.contentResolver.openInputStream(uri)?.use { _ ->
                }
            } catch (e: Exception) {
                _splitStatus.emit(UiMessage(getApplication<Application>().getString(R.string.error_reading_pdf, e.message), MessageType.Error))
            }
        }
    }

    fun protectPdf(
        fileName: String,
        password: String,
        confirmPassword: String,
    ) {
        val uri = _selectedPdfUri.value ?: return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>().applicationContext
                val outputDir = context.filesDir
                val outputFile = File(outputDir, if (fileName.endsWith(".pdf")) fileName else "$fileName.pdf")

                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    FileOutputStream(outputFile).use { outputStream ->
                        val success = PdfManager.protectPdf(inputStream, outputStream, password, confirmPassword)
                        if (success) {
                            _splitStatus.emit(UiMessage(getApplication<Application>().getString(R.string.pdf_protected, outputFile.name), MessageType.Success))
                            _selectedPdfUri.value = null
                        } else {
                            _splitStatus.emit(UiMessage(getApplication<Application>().getString(R.string.error_protecting_pdf), MessageType.Error))
                        }
                    }
                } ?: run {
                    _splitStatus.emit(UiMessage(getApplication<Application>().getString(R.string.could_not_open_file), MessageType.Error))
                }
            } catch (e: Exception) {
                _splitStatus.emit(UiMessage(getApplication<Application>().getString(R.string.error_protecting_pdf_detail, e.message), MessageType.Error))
            }
        }
    }
}
