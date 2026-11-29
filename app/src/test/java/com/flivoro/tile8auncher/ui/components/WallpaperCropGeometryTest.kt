package com.flivoro.tile8auncher.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperCropGeometryTest {
    @Test fun draggingToEachEdgeUsesTheRequestedImageRegion() {
        val left = wallpaperCropFrame(4000f, 2000f, 100f, 200f,
            WallpaperCropSpec(panX = 1f))
        val right = wallpaperCropFrame(4000f, 2000f, 100f, 200f,
            WallpaperCropSpec(panX = -1f))
        assertEquals(0f, left.left, .001f)
        assertEquals(100f, right.left + right.width, .001f)
        assertEquals(0f, left.top, .001f)
    }

    @Test fun normalizedCropMatchesExportAtDifferentResolution() {
        val spec = WallpaperCropSpec(zoom = 2.3f, panX = -.73f, panY = .41f)
        val preview = wallpaperCropFrame(2400f, 1600f, 180f, 400f, spec)
        val export = wallpaperCropFrame(2400f, 1600f, 1080f, 2400f, spec)
        assertEquals(preview.left * 6f, export.left, .01f)
        assertEquals(preview.top * 6f, export.top, .01f)
        assertEquals(preview.width * 6f, export.width, .01f)
        assertEquals(preview.height * 6f, export.height, .01f)
    }

    @Test fun fitShowsTheEntireImageWithoutCropping() {
        val frame = wallpaperCropFrame(4000f, 2000f, 100f, 200f, WallpaperCropSpec(fit = true))
        assertEquals(100f, frame.width, .001f)
        assertEquals(50f, frame.height, .001f)
        assertEquals(0f, frame.left, .001f)
        assertEquals(75f, frame.top, .001f)
        assertEquals(0f, frame.overflowX, .001f)
        assertEquals(0f, frame.overflowY, .001f)
    }

    @Test fun outputMatchesDeviceAspectInPortraitAndLandscape() {
        for (aspect in listOf(1080f / 2400f, 2400f / 1080f, 1f)) {
            val (w, h) = wallpaperCropOutputSize(aspect, 2560)
            assertTrue(maxOf(w, h) <= 2560)
            assertEquals(aspect, w.toFloat() / h, .003f)
        }
    }
}
