package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.presentation.components.feedback.MessageType
import com.davi.dev.scannermlkit.presentation.components.feedback.UiMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

val Context.dataStore by preferencesDataStore(name = "user_preferences")

class HomeViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive = _isSearchActive.asStateFlow()

    @Suppress("ktlint:standard:backing-property-naming")
    private val _files = MutableStateFlow<List<File>>(emptyList())

    val filteredFiles =
        combine(_files, _searchQuery) { files, query ->
            if (query.isEmpty()) {
                files
            } else {
                files.filter { it.name.contains(query, ignoreCase = true) }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    private val _saveStatus = MutableSharedFlow<UiMessage>()
    val saveStatus: SharedFlow<UiMessage> = _saveStatus.asSharedFlow()

    private val tooltipShownKey = booleanPreferencesKey("has_shown_home_tooltip")

    val hasShownTooltip =
        application.dataStore.data
            .map { preferences ->
                preferences[tooltipShownKey] ?: false
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = false,
            )

    init {
        loadFiles()
    }

    fun markTooltipAsShown() {
        viewModelScope.launch(Dispatchers.IO) {
            getApplication<Application>().dataStore.edit { preferences ->
                preferences[tooltipShownKey] = true
            }
        }
    }

    fun loadFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val filesDir = getApplication<Application>().filesDir
            val pdfFiles =
                filesDir
                    .listFiles { file ->
                        file.name.endsWith(".pdf")
                    }?.sortedByDescending { it.lastModified() } ?: emptyList()
            _files.value = pdfFiles
        }
    }

    fun deleteFile(file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            if (file.exists() && file.delete()) {
                withContext(Dispatchers.Main) {
                    _files.value = _files.value.filter { it.absolutePath != file.absolutePath }
                }
                _saveStatus.emit(UiMessage(app.getString(R.string.file_deleted), MessageType.Success))
            } else {
                _saveStatus.emit(UiMessage(app.getString(R.string.delete_failed), MessageType.Error))
            }
        }
    }

    fun renameFile(
        oldFile: File,
        newName: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val name = newName.trim().let { if (it.endsWith(".pdf", ignoreCase = true)) it else "$it.pdf" }
            val newFile = File(oldFile.parentFile, name)
            val error =
                when {
                    name.any { it in INVALID_NAME_CHARS } -> app.getString(R.string.rename_invalid_name)
                    newFile.exists() && newFile.absolutePath != oldFile.absolutePath -> app.getString(R.string.rename_exists, name)
                    !oldFile.renameTo(newFile) -> app.getString(R.string.rename_failed)
                    else -> null
                }
            if (error != null) {
                _saveStatus.emit(UiMessage(error, MessageType.Error))
                return@launch
            }
            withContext(Dispatchers.Main) {
                _files.value =
                    _files.value.map { currentFile ->
                        if (currentFile.absolutePath == oldFile.absolutePath) newFile else currentFile
                    }
            }
            _saveStatus.emit(UiMessage(app.getString(R.string.renamed_to, name), MessageType.Success))
        }
    }

    fun printPdf(
        context: Context,
        file: File,
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = context.getString(R.string.print_job_name, file.name)

        val pda =
            object : PrintDocumentAdapter() {
                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback?,
                ) {
                    try {
                        FileInputStream(file.absolutePath).use { input ->
                            FileOutputStream(destination?.fileDescriptor).use { output ->
                                input.copyTo(output)
                            }
                        }
                        callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    }
                }

                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: Bundle?,
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }

                    val info =
                        PrintDocumentInfo
                            .Builder(jobName)
                            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                            .build()
                    callback?.onLayoutFinished(info, true)
                }
            }

        printManager.print(jobName, pda, null)
    }

    fun savePdfToDownloads(
        context: Context,
        sourceFile: File,
        newFileName: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val resolver = context.contentResolver
            val contentValues =
                ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, newFileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }

            var success = false
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)

            uri?.let { destinationUri ->
                try {
                    context.contentResolver.openOutputStream(destinationUri)?.use { outputStream ->
                        sourceFile.inputStream().use { inputStream ->
                            inputStream.copyTo(outputStream)
                        }
                    }
                    success = true
                } catch (e: Exception) {
                    e.printStackTrace()
                    success = false
                }
            }

            withContext(Dispatchers.Main) {
                if (success) {
                    _saveStatus.emit(UiMessage(context.getString(R.string.pdf_saved_to_downloads), MessageType.Success))
                } else {
                    _saveStatus.emit(UiMessage(context.getString(R.string.failed_to_save_pdf), MessageType.Error))
                }
            }
        }
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _isSearchActive.value = false
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onSearchActiveChange(active: Boolean) {
        _isSearchActive.value = active
    }
}

private const val INVALID_NAME_CHARS = "/\\:*?\"<>|"
