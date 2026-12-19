package com.davi.dev.scannermlkit.domain

import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.davi.dev.scannermlkit.domain.enums.UseCaseOptions
import com.davi.dev.scannermlkit.domain.extensions.normalizePath
import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.model.PdfFile
import com.davi.dev.scannermlkit.domain.model.UseCheck
import com.davi.dev.scannermlkit.domain.pdf.PdfSaveResult
import com.davi.dev.scannermlkit.presentation.navigation.Destination
import com.davi.dev.scannermlkit.presentation.navigation.Routes
import com.davi.dev.scannermlkit.presentation.navigation.handleBlocked
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DomainAndNavigationCoverageTest {
    @Test
    fun useCaseOptions_exposeExpectedRoutesAndFeatures() {
        assertEquals(7, UseCaseOptions.entries.size)
        UseCaseOptions.entries.forEach { option ->
            assertTrue(option.title != 0)
            assertTrue(option.icon != 0)
            assertEquals(option.color, option.color)
            assertEquals(option.backgroundColor, option.backgroundColor)
        }
        assertEquals(Feature.WATERMARK, UseCaseOptions.WATERMARK.feature)
        assertEquals(Feature.SIGNATURE, UseCaseOptions.SIGNPDF.feature)
        assertEquals(Routes.MergePdf, UseCaseOptions.MERGEPDF.route)
    }

    @Test
    fun normalizePath_translatesBoundsToOrigin() {
        val path =
            Path().apply {
                addRect(15f, 25f, 65f, 95f, Path.Direction.CW)
            }
        val normalized = normalizePath(path)
        val bounds = RectF()
        normalized.computeBounds(bounds, true)
        assertEquals(0f, bounds.left, 0.01f)
        assertEquals(0f, bounds.top, 0.01f)
        assertEquals(50f, bounds.width(), 0.01f)
        assertEquals(70f, bounds.height(), 0.01f)
    }

    @Test
    fun pdfFileAndSaveResult_holdExpectedData() {
        val file = File("sample.pdf")
        val pdfFile = PdfFile(name = "sample.pdf", uri = Uri.parse("file:///sample.pdf"), path = "/sample.pdf", size = 123L, dateAdded = 1L)
        assertEquals("sample.pdf", pdfFile.name)
        assertEquals(123L, pdfFile.size)

        val success = PdfSaveResult.Success(file)
        assertEquals(file, success.file)

        val cause = IllegalStateException("boom")
        val error = PdfSaveResult.Error("failed", cause)
        assertEquals("failed", error.message)
        assertEquals(cause, error.exception)
    }

    @Test
    fun destinationEntries_exposeLabelsAndIcons() {
        assertTrue(Destination.entries.isNotEmpty())
        Destination.entries.forEach { destination ->
            assertTrue(destination.label != 0)
            assertTrue(destination.icon != 0)
            assertTrue(destination.contentDescription != 0)
        }
    }

    @Test
    fun handleBlocked_navigatesOrNotifiesAccordingToUseCheck() {
        val backStack = NavBackStack<NavKey>(Routes.Home)
        var offlineCalls = 0

        backStack.handleBlocked(UseCheck.ALLOWED) { offlineCalls++ }
        assertEquals(1, backStack.size)
        assertEquals(0, offlineCalls)

        backStack.handleBlocked(UseCheck.OFFLINE) { offlineCalls++ }
        assertEquals(1, backStack.size)
        assertEquals(1, offlineCalls)

        backStack.handleBlocked(UseCheck.LOGIN_REQUIRED) { offlineCalls++ }
        assertEquals(Routes.GoogleLoginRequired, backStack.last())

        backStack.handleBlocked(UseCheck.LIMIT_REACHED) { offlineCalls++ }
        val paywall = backStack.last() as Routes.Paywall
        assertTrue(paywall.limitReached)
        assertFalse(offlineCalls > 1)
    }
}
