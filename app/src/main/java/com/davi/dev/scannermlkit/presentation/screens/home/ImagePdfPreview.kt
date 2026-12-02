package com.davi.dev.scannermlkit.presentation.screens.home

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.graphics.shapes.RoundedPolygon
import com.davi.dev.scannermlkit.R
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ImagePdfPreview(
    file: File,
    modifier: Modifier = Modifier,
) {
    val bitmap =
        remember(file) {
            try {
                val fileDescriptor =
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val pdfRenderer = PdfRenderer(fileDescriptor)
                val page = pdfRenderer.openPage(0)
                val bitmap = createBitmap(page.width, page.height)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                pdfRenderer.close()
                fileDescriptor.close()
                bitmap
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

    Box(
        modifier =
        modifier
            .size(70.dp)
            .clip(RoundedPolygon(MaterialShapes.Square).toShape(0)),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentScale = ContentScale.FillBounds,
                contentDescription = stringResource(R.string.pdf_preview_of, file.name),
                modifier =
                Modifier
                    .aspectRatio(1f)
                    .background(Color.White),
            )
        } else {
            Box(
                modifier =
                Modifier
                    .aspectRatio(1f)
                    .fillMaxWidth()
                    .background(Color.White),
            )
        }
    }
}
