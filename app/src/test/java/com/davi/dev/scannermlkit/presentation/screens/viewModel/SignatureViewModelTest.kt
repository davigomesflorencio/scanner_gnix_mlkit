package com.davi.dev.scannermlkit.presentation.screens.viewModel

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SignatureViewModelTest {
    private val vm = SignatureViewModel()

    private fun draw(from: Offset = Offset(10f, 10f), to: Offset = Offset(110f, 60f)) {
        vm.startNewPath(from)
        vm.addPointToPath(to)
    }

    @Test
    fun saveSignature_withNothingDrawnDoesNotAddAnything() {
        vm.saveSignature()
        assertTrue(vm.recentSignatures.isEmpty())
    }

    @Test
    fun saveSignature_storesTheDrawingWithItsSizeAndColorAndClearsTheCanvas() {
        vm.setSelectedColor(Color.Blue)
        draw()
        vm.saveSignature(scale = 2f, offsetX = 5f, offsetY = 6f)

        val saved = vm.recentSignatures.single()
        assertEquals(100f, saved.width, 0.5f)
        assertEquals(50f, saved.height, 0.5f)
        assertEquals(Color.Blue, saved.color)
        assertEquals(2f, saved.scale, 0f)
        assertEquals(5f, saved.offsetX, 0f)
        assertTrue(vm.currentPath.isEmpty)
        assertNull(vm.currentSignatureData)
    }

    @Test
    fun keepsOnlyTheLastThreeSignatures() {
        (1..4).forEach { i ->
            draw(to = Offset(10f + i * 10f, 50f))
            vm.saveSignature()
        }
        assertEquals(3, vm.recentSignatures.size)
        assertEquals(20f, vm.recentSignatures.first().width, 0.5f)
    }

    @Test
    fun loadSignature_restoresThePathColorAndData() {
        vm.setSelectedColor(Color.Red)
        draw()
        vm.saveSignature()
        val saved = vm.recentSignatures.single()

        vm.setSelectedColor(Color.Black)
        vm.loadSignature(saved)

        assertEquals(Color.Red, vm.selectedPathColor)
        assertEquals(saved, vm.currentSignatureData)
        assertFalse(vm.currentPath.isEmpty)
    }

    @Test
    fun startingANewPathResetsTheLoadedSignature() {
        draw()
        vm.saveSignature()
        vm.loadSignature(vm.recentSignatures.single())
        assertNotNull(vm.currentSignatureData)

        vm.startNewPath(Offset(0f, 0f))

        assertNull(vm.currentSignatureData)
    }

    @Test
    fun clearSignature_emptiesTheCanvas() {
        draw()
        vm.clearSignature()
        assertTrue(vm.currentPath.isEmpty)
    }

    @Test
    fun setCanvasSize_isStored() {
        vm.setCanvasSize(300f, 200f)
        assertEquals(300f, vm.canvasWidth, 0f)
        assertEquals(200f, vm.canvasHeight, 0f)
    }
}
