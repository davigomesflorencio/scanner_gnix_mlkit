package com.davi.dev.scannermlkit.presentation.screens.history

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.domain.date.DateUtil.formatDate
import com.davi.dev.scannermlkit.presentation.navigation.Routes
import com.davi.dev.scannermlkit.presentation.screens.home.ImagePdfPreview
import com.davi.dev.scannermlkit.presentation.screens.viewModel.HistoryViewModel
import java.io.File

@Composable
fun HistoryScreen(
    backStack: NavBackStack<NavKey>,
    viewModel: HistoryViewModel = viewModel(),
) {
    val documents = viewModel.documents.collectAsLazyPagingItems()

    // New files may have been created since the last visit.
    LaunchedEffect(Unit) { documents.refresh() }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (documents.loadState.refresh is LoadState.NotLoading && documents.itemCount == 0) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.history_empty), style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    count = documents.itemCount,
                    key = documents.itemKey { it.path },
                ) { index ->
                    documents[index]?.let { file ->
                        HistoryItem(file) { backStack.add(Routes.ViewDocument(file.path)) }
                    }
                }
                if (documents.loadState.append is LoadState.Loading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun HistoryItem(
    file: File,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.export_pdf)
    Card(
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            ImagePdfPreview(file = file, modifier = Modifier.size(70.dp))
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(file.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(formatDate(file.lastModified()), style = MaterialTheme.typography.labelMedium)
                Text(
                    stringResource(operationOf(file.name)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = { sharePdf(context, file, chooserTitle) }) {
                Icon(
                    painterResource(R.drawable.ic_share),
                    contentDescription = stringResource(R.string.share_doc),
                )
            }
        }
    }
}

private fun sharePdf(
    context: Context,
    file: File,
    chooserTitle: String,
) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_STREAM, uri)
            type = "application/pdf"
            clipData = ClipData.newUri(context.contentResolver, file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}

// Output names are set by each operation; a renamed file falls back to the generic label.
@StringRes
private fun operationOf(name: String): Int = when {
    name.startsWith("scan_") -> R.string.op_scan
    name.startsWith("document_") -> R.string.op_merge
    name.startsWith("split_") -> R.string.op_split
    name.startsWith("protect_") -> R.string.op_protect
    name.startsWith("compressed_") -> R.string.op_compress
    name.startsWith("watermarked_") -> R.string.op_watermark
    name.startsWith("output_") -> R.string.op_sign
    else -> R.string.op_pdf
}
