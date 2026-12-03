package com.davi.dev.scannermlkit.presentation.components

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.domain.date.DateUtil.formatDate
import com.davi.dev.scannermlkit.presentation.screens.home.ImagePdfPreview
import java.io.File
import java.io.FileOutputStream

/** A readable file for the picked [uri] (content uris are copied to the cache) and the name to show for it. */
internal fun pickedPdf(
    context: Context,
    uri: Uri,
): Pair<File, String>? = when (uri.scheme) {
    "file" -> uri.path?.let(::File)?.let { it to it.name }

    "content" ->
        try {
            val name =
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && index != -1) cursor.getString(index) else null
                } ?: uri.lastPathSegment
            name?.let {
                // the name comes from another app, so it must not be able to point outside the cache
                val copy = File(context.cacheDir, "temp_pdf_${System.currentTimeMillis()}_${it.substringAfterLast('/')}")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(copy).use { output -> input.copyTo(output) }
                }
                copy to it
            }
        } catch (e: Exception) {
            Log.e("PDFSimpleItem", "Error processing content Uri to File: $uri", e)
            null
        }

    else -> null
}

@Composable
fun PDFSimpleItem(uri: Uri) {
    val context = LocalContext.current

    val picked = remember(uri) { pickedPdf(context, uri) }
    val file = picked?.first

    val unknownDate = stringResource(R.string.unknown_date)
    val fileName = picked?.second ?: uri.lastPathSegment ?: stringResource(R.string.unknown_file_name)

    val formattedDate =
        remember(file) {
            file?.lastModified()?.let { formatDate(it) } ?: unknownDate
        }

    Card(
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        modifier =
        Modifier
            .fillMaxWidth()
            .padding(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp),
        ) {
            file?.let {
                ImagePdfPreview(
                    file = it,
                    modifier =
                    Modifier
                        .size(64.dp),
                )
            } ?: run {
                // Placeholder or error message if the file cannot be derived
                Box(
                    modifier =
                    Modifier
                        .size(64.dp)
                        .clip(CircleShape),
                ) {
                }
            }

            Column(
                modifier =
                Modifier
                    .padding(horizontal = 3.dp)
                    .fillMaxWidth()
                    .padding(8.dp),
            ) {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Clip,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
