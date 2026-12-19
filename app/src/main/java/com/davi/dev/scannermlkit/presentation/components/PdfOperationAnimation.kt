package com.davi.dev.scannermlkit.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.davi.dev.scannermlkit.presentation.theme.ScannermlkitTheme

enum class PdfOperation { MERGE, SPLIT, COMPRESS, PROTECT, WATERMARK }

private const val DURATION_MS = 1800

/** A looping drawing of what [operation] does to a page, shown on the intro card of its screen. */
@Composable
fun PdfOperationAnimation(
    operation: PdfOperation,
    modifier: Modifier = Modifier,
) {
    val progress by rememberInfiniteTransition(label = "pdfOperation").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(DURATION_MS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "progress",
    )
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    val paper = MaterialTheme.colorScheme.surface
    val accent = MaterialTheme.colorScheme.primary

    Canvas(modifier.fillMaxWidth().height(96.dp)) {
        val t = progress
        val w = size.height * 0.55f
        val h = size.height * 0.85f
        val center = Offset(size.width / 2, size.height / 2)
        val top = center.y - h / 2
        val left = center.x - w / 2
        val gap = 6.dp.toPx()

        when (operation) {
            PdfOperation.MERGE -> {
                page(lerp(center.x - w * 1.4f, left - gap, t), top, w, h, paper, ink)
                page(lerp(center.x + w * 0.4f, left + gap, t), top, w, h, paper, ink)
            }

            PdfOperation.SPLIT -> {
                val apart = t * w * 0.35f
                clipRect(left = left - apart, right = center.x - apart) { page(left - apart, top, w, h, paper, ink) }
                clipRect(left = center.x + apart, right = left + w + apart) { page(left + apart, top, w, h, paper, ink) }
                drawLine(
                    accent.copy(alpha = 1f - t),
                    Offset(center.x, top - gap),
                    Offset(center.x, top + h + gap),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx())),
                )
            }

            PdfOperation.COMPRESS -> {
                scale(lerp(1f, 0.55f, t), pivot = center) { page(left, top, w, h, paper, ink) }
                for (side in listOf(-1f, 1f)) {
                    val x = center.x + side * (w / 2 + lerp(26.dp.toPx(), 12.dp.toPx(), t))
                    val tip = Offset(x - side * 8.dp.toPx(), center.y)
                    val stroke = 3.dp.toPx()
                    drawLine(accent, tip, Offset(x, center.y - 7.dp.toPx()), stroke, StrokeCap.Round)
                    drawLine(accent, tip, Offset(x, center.y + 7.dp.toPx()), stroke, StrokeCap.Round)
                }
            }

            PdfOperation.PROTECT -> {
                page(left, top, w, h, paper, ink)
                val bodyW = w * 0.55f
                val bodyH = bodyW * 0.75f
                val bodyTop = center.y - bodyH * 0.1f
                val shackle = bodyW * 0.6f
                val lift = (1f - t) * 8.dp.toPx()
                drawArc(
                    accent,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(center.x - shackle / 2, bodyTop - shackle / 2 - lift),
                    size = Size(shackle, shackle),
                    style = Stroke(3.dp.toPx()),
                )
                drawRoundRect(accent, Offset(center.x - bodyW / 2, bodyTop), Size(bodyW, bodyH), CornerRadius(3.dp.toPx()))
            }

            PdfOperation.WATERMARK -> {
                page(left, top, w, h, paper, ink)
                rotate(-35f, pivot = center) {
                    for (shift in listOf(-14.dp.toPx(), 14.dp.toPx())) {
                        drawRoundRect(
                            accent.copy(alpha = 0.55f * t),
                            Offset(center.x - w * 0.3f, center.y + shift - 5.dp.toPx()),
                            Size(w * 0.6f, 10.dp.toPx()),
                            CornerRadius(5.dp.toPx()),
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.page(
    left: Float,
    top: Float,
    w: Float,
    h: Float,
    paper: Color,
    ink: Color,
) {
    val corner = CornerRadius(w * 0.08f)
    drawRoundRect(paper, Offset(left, top), Size(w, h), corner)
    drawRoundRect(ink, Offset(left, top), Size(w, h), corner, style = Stroke(2.dp.toPx()))
    repeat(4) { i ->
        val y = top + h * (0.22f + i * 0.17f)
        val end = if (i == 3) 0.55f else 0.82f
        drawLine(ink.copy(alpha = 0.5f), Offset(left + w * 0.18f, y), Offset(left + w * end, y), 2.dp.toPx(), StrokeCap.Round)
    }
}

@Preview(showBackground = true)
@Composable
private fun PdfOperationAnimationPreview() {
    ScannermlkitTheme {
        PdfOperationAnimation(PdfOperation.PROTECT)
    }
}
