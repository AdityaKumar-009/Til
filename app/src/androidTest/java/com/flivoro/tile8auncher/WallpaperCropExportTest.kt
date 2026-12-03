package com.flivoro.tile8auncher

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.flivoro.tile8auncher.ui.components.LauncherImageCache
import com.flivoro.tile8auncher.ui.components.WallpaperCropSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WallpaperCropExportTest {
    @Test fun selectedEdgeIsSavedInsteadOfCenterCrop() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = Bitmap.createBitmap(300, 100, Bitmap.Config.ARGB_8888)
        for (y in 0 until 100) for (x in 0 until 300) {
            source.setPixel(x, y, when {
                x < 100 -> Color.RED
                x < 200 -> Color.GREEN
                else -> Color.BLUE
            })
        }
        try {
            for ((pan, expected) in listOf(1f to Color.RED, -1f to Color.BLUE)) {
                val uri = checkNotNull(LauncherImageCache.saveWallpaperCrop(
                    context, source, WallpaperCropSpec(panX = pan), 1f))
                try {
                    val exported = checkNotNull(LauncherImageCache.getOrDecode(context, uri))
                    assertEquals(exported.width, exported.height)
                    assertEquals(expected, exported.getPixel(exported.width / 2, exported.height / 2))
                } finally {
                    LauncherImageCache.retireImportedWallpaper(context, uri)
                }
            }
            val uri = checkNotNull(LauncherImageCache.saveWallpaperCrop(
                context, source, WallpaperCropSpec(fit = true), .5f))
            try {
                val exported = checkNotNull(LauncherImageCache.getOrDecode(context, uri))
                assertEquals(.5f, exported.width.toFloat() / exported.height, .001f)
                assertEquals(Color.BLACK, exported.getPixel(exported.width / 2, 0))
                assertTrue(Color.green(exported.getPixel(exported.width / 2, exported.height / 2)) > 200)
            } finally {
                LauncherImageCache.retireImportedWallpaper(context, uri)
            }
        } finally {
            source.recycle()
        }
    }
}
