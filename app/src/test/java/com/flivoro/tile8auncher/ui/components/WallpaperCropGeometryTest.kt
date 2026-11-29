package com.flivoro.tile8auncher.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperCropGeometryTest {
    @Test fun editorShowsFullImageAndSelectionMapsToExport() {
        val spec = WallpaperCropSpec(zoom = 2f, panX = -.4f, panY = .2f)
        val selection = wallpaperCropSelection(400f, 200f, 300f, 400f, .5f, spec)
        assertEquals(300f, selection.imageWidth, .001f)
        assertEquals(150f, selection.imageHeight, .001f)
        assertTrue(selection.left > selection.imageLeft)
        assertTrue(selection.right < selection.imageLeft + selection.imageWidth)
        assertEquals(.5f, selection.width / selection.height, .001f)
        val exported = wallpaperCropFrame(400f, 200f, 100f, 200f, spec)
        assertEquals(-exported.left / exported.width,
            (selection.left - selection.imageLeft) / selection.imageWidth, .001f)
        assertEquals(-exported.top / exported.height,
            (selection.top - selection.imageTop) / selection.imageHeight, .001f)
        val moved = moveWallpaperCropSelection(spec, selection, 10f, 0f)
        val movedSelection = wallpaperCropSelection(400f, 200f, 300f, 400f, .5f, moved)
        assertEquals(selection.left + 10f, movedSelection.left, .001f)
    }

    @Test fun selectionMatchesExportAcrossPortraitAndLandscapeRatios() {
        for (aspect in listOf(.1f, .45f, .5f, .75f, 1f, 1.5f, 2.2f, 10f)) {
            for ((sw, sh) in listOf(400f to 200f, 200f to 400f, 300f to 300f)) {
                for (zoom in listOf(1f, 2f, 6f)) {
                    for (pan in listOf(-1f, 0f, 1f)) {
                        val spec = WallpaperCropSpec(zoom, pan, -pan)
                        val s = wallpaperCropSelection(sw, sh, 300f, 400f, aspect, spec)
                        val e = wallpaperCropFrame(sw, sh, aspect * 2000f, 2000f, spec)
                        assertEquals(-e.left / e.width, (s.left - s.imageLeft) / s.imageWidth, .001f)
                        assertEquals(-e.top / e.height, (s.top - s.imageTop) / s.imageHeight, .001f)
                        assertEquals(aspect * 2000f / e.width, s.width / s.imageWidth, .001f)
                        assertEquals(2000f / e.height, s.height / s.imageHeight, .001f)
                    }
                }
            }
        }
    }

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
