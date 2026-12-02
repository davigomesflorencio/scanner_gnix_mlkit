package com.davi.dev.scannermlkit.domain.enums

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.navigation3.runtime.NavKey
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.presentation.navigation.Routes

enum class UseCaseOptions(
    @StringRes var title: Int,
    var icon: Int,
    var color: Color,
    var backgroundColor: Color = Color.White,
    var route: NavKey,
) {
    SCANCODE(
        R.string.tool_scan_code,
        R.drawable.ic_scan_qr_code,
        color = Color(0xFFfda82f),
        backgroundColor = Color(0XFFfff7eb),
        route = Routes.ScanQrCode,
    ),
    WATERMARK(
        R.string.tool_watermark,
        R.drawable.ic_watermark,
        color = Color(0xFFa9715e),
        backgroundColor = Color(0XFFfbf2f1),
        route = Routes.WatermarkPdf,
    ),
    SPLITPDF(
        R.string.split_pdf,
        R.drawable.ic_split,
        color = Color(0xFF7b5eff),
        backgroundColor = Color(0XFFf0f1fe),
        route = Routes.SplitPdf,
    ),
    MERGEPDF(
        R.string.merge_pdf,
        R.drawable.ic_combine,
        color = Color(0xFFfb6062),
        backgroundColor = Color(0XFFfff1f1),
        route = Routes.MergePdf,
    ),
    PROTECTPDF(
        R.string.tool_protect_pdf,
        R.drawable.ic_protected,
        color = Color(0xFF30d79c),
        backgroundColor = Color(0XFFebf7f6),
        route = Routes.ProtectPdf,
    ),
    COMPRESSPDF(
        R.string.tool_compress_pdf,
        R.drawable.ic_wand,
        color = Color(0xFFfba322),
        backgroundColor = Color(0XFFfff7eb),
        route = Routes.CompressPdf,
    ),
    SIGNPDF(
        R.string.sign_pdf,
        R.drawable.ic_file_pen,
        color = Color(0xFFfc7e7f),
        backgroundColor = Color(0XFFfff1f1),
        route = Routes.SignPDF,
    ),
    ALLTOOLS(
        R.string.tool_all_tools,
        R.drawable.ic_grid_2x2,
        color = Color(0xFF4d6aff),
        backgroundColor = Color(0XFFf1f2fe),
        route = Routes.AllTools,
    ),
}
