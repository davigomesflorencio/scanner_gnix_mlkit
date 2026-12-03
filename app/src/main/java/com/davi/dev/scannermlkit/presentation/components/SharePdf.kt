package com.davi.dev.scannermlkit.presentation.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** Opens the system share sheet for [file]; the PDF is exposed through the app FileProvider. */
fun Context.sharePdf(
    file: File,
    chooserTitle: String,
) {
    val uri = FileProvider.getUriForFile(this, "$packageName.provider", file)
    val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_STREAM, uri)
            type = "application/pdf"
            clipData = ClipData.newUri(contentResolver, file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    startActivity(Intent.createChooser(shareIntent, chooserTitle))
}
