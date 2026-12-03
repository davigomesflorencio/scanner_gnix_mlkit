package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.data.repository.UsageRepositoryImpl
import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.model.UseCheck
import com.davi.dev.scannermlkit.domain.pdf.PdfManager
import com.davi.dev.scannermlkit.domain.repository.UsageRepository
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

class WatermarkPdfViewModel @JvmOverloads constructor(
    application: Application,
    private val usage: UsageRepository = UsageRepositoryImpl.default(application),
) : AndroidViewModel(application) {
    val remainingUses = usage.remaining(Feature.WATERMARK)

    private val _blocked = MutableSharedFlow<UseCheck>()
    val blocked: SharedFlow<UseCheck> = _blocked

    private val _pdfFileUri = MutableStateFlow<Uri?>(null)
    val pdfFileUri: StateFlow<Uri?> = _pdfFileUri

    private val _watermarkStatus = MutableSharedFlow<UiMessage>()
    val watermarkStatus: SharedFlow<UiMessage> = _watermarkStatus

    fun setFileUri(uri: Uri) {
        _pdfFileUri.value = uri
    }

    fun addWatermark(
        text: String,
        fileName: String,
        tiled: Boolean = true,
    ) {
        val uri = _pdfFileUri.value ?: return

        viewModelScope.launch(Dispatchers.IO) {
            val check = usage.check(Feature.WATERMARK)
            if (check != UseCheck.ALLOWED) {
                _blocked.emit(check)
                return@launch
            }
            try {
                val context = getApplication<Application>().applicationContext
                val outputDir = context.filesDir
                val outputFile = File(outputDir, "$fileName.pdf")

                val inputStream = context.contentResolver.openInputStream(uri)

                if (inputStream != null) {
                    val success =
                        inputStream.use { input ->
                            FileOutputStream(outputFile).use { outputStream ->
                                PdfManager.addWatermark(input, outputStream, text, tiled)
                            }
                        }

                    if (success) {
                        usage.registerUse(Feature.WATERMARK)
                        _watermarkStatus.emit(UiMessage(getApplication<Application>().getString(R.string.watermark_added, outputFile.name), MessageType.Success))
                        _pdfFileUri.value = null
                    } else {
                        _watermarkStatus.emit(UiMessage(getApplication<Application>().getString(R.string.watermark_failed), MessageType.Error))
                    }
                } else {
                    _watermarkStatus.emit(UiMessage(getApplication<Application>().getString(R.string.could_not_open_file_short), MessageType.Error))
                }
            } catch (e: Exception) {
                _watermarkStatus.emit(UiMessage(getApplication<Application>().getString(R.string.error_generic, e.message), MessageType.Error))
            }
        }
    }
}
