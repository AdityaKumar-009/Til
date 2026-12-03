package com.flivoro.tile8auncher

import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import com.flivoro.tile8auncher.ui.components.TileWallpaperPageSpace
import com.flivoro.tile8auncher.ui.components.LocalTileWallpaperPageSpace
import com.flivoro.tile8auncher.ui.phone.panoramaPagePlacement
import com.flivoro.tile8auncher.ui.components.LocalTileWallpaperMaskProjection
import com.flivoro.tile8auncher.ui.components.LocalTileWallpaperRedraw
import com.flivoro.tile8auncher.ui.components.LocalTileWallpaperOffset
import com.flivoro.tile8auncher.ui.components.WallpaperParallax
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.flivoro.tile8auncher.ui.components.LauncherImageCache
import com.flivoro.tile8auncher.features.LauncherFeatureStore
import com.flivoro.tile8auncher.features.LauncherUiMode
import com.flivoro.tile8auncher.features.PhoneBackgroundStyle
import com.flivoro.tile8auncher.ui.components.PhoneTilePicture
import com.flivoro.tile8auncher.ui.components.StartPersonalization
import com.flivoro.tile8auncher.ui.components.stationaryWallpaperShaderMatrix
import com.flivoro.tile8auncher.ui.phone.phonePhotoPlane
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

/** Verify the actual screen pixels, not just a tile's local crop coordinates. */
@RunWith(AndroidJUnit4::class)
class StationaryTileWallpaperRenderTest {
    @get:Rule val compose = createComposeRule()

    @Test fun transformedTileMasksRevealUnchangedScreenPixels() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        StartPersonalization.ensureLoaded(context)
        val previousUri = StartPersonalization.customWallpaperUri
        val fixture = File.createTempFile("stationary-wallpaper-", ".png", context.cacheDir)
        val bitmap = Bitmap.createBitmap(128, 256, Bitmap.Config.ARGB_8888)
        for (y in 0 until bitmap.height) for (x in 0 until bitmap.width) {
            bitmap.setPixel(x, y, android.graphics.Color.rgb(
                55 + (x * 5 + y * 2) % 180,
                45 + (x * 3 + y * 4) % 190,
                65 + (x * 2 + y * 5) % 160,
            ))
        }
        fixture.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val uri = Uri.fromFile(fixture).toString()
        val phase = mutableIntStateOf(0)
        try {
            assertNotNull(LauncherImageCache.getOrDecode(context, uri))
            StartPersonalization.setCustomWallpaperUri(context, uri)
            fun manualMatrix(width: Float, height: Float): Matrix =
                if (phase.intValue == 2 || phase.intValue == 3)
                    phonePhotoPlane(width, height, scale = 1.22f, rotationY = 12f,
                        rotationZ = -8f, translationX = -width * .08f,
                        translationY = height * .06f)
                else Matrix()

            compose.setContent {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    Box(Modifier.offset(40.dp, 65.dp).size(160.dp)
                        .testTag("stationary-photo-mask")
                        .graphicsLayer {
                            if (phase.intValue == 1 || phase.intValue == 3) {
                                scaleX = 1.20f
                                scaleY = 1.12f
                                translationX = size.width * .16f
                                translationY = -size.height * .08f
                                rotationZ = 13f
                            } else {
                                scaleX = 1f
                                scaleY = 1f
                                translationX = 0f
                                translationY = 0f
                                rotationZ = 0f
                            }
                        }
                        .drawWithContent {
                            val canvas = drawContext.canvas.nativeCanvas
                            val save = canvas.save()
                            canvas.concat(manualMatrix(size.width, size.height))
                            drawContent()
                            canvas.restoreToCount(save)
                        }) {
                        CompositionLocalProvider(LocalTileWallpaperMaskProjection provides
                            { w, h ->
                                when (phase.intValue) {
                                    4 -> phonePhotoPlane(w, h, scale = .94f, rotationX = 9f, rotationY = -9f)
                                    5 -> phonePhotoPlane(w, h, scale = .94f, rotationX = -9f, rotationY = 9f)
                                    6 -> phonePhotoPlane(w, h, scale = .94f, rotationX = 9f, rotationY = 9f)
                                    7 -> phonePhotoPlane(w, h, scale = .94f, rotationX = -9f, rotationY = -9f)
                                    8 -> phonePhotoPlane(w, h, scale = .95f)
                                    else -> null
                                }
                            }) {
                            PhoneTilePicture(
                                Modifier.fillMaxSize(), 0, 0f, 0f, 1f, 1f,
                                inverseTileProjection = { w, h ->
                                    Matrix().takeIf { manualMatrix(w, h).invert(it) }
                                },
                                redrawSignal = { phase.intValue; Unit },
                            )
                        }
                    }
                }
            }
            compose.waitForIdle()
            val bounds = compose.onNodeWithTag("stationary-photo-mask").fetchSemanticsNode().boundsInRoot
            val baseline = compose.onRoot().captureToImage().asAndroidBitmap()
            val samples = (-2..2).flatMap { y ->
                (-2..2).map { x ->
                    (bounds.center.x + x * bounds.width * .065f).roundToInt() to
                        (bounds.center.y + y * bounds.height * .065f).roundToInt()
                }
            }
            assertTrue("The wallpaper must actually be visible in the initial mask",
                samples.all { (x, y) -> baseline.getPixel(x, y) != android.graphics.Color.BLACK })
            // Includes every pressed corner and a centre press. The mask may
            // move, but the overlapping screen pixels must remain unchanged.
            for (frame in 1..8) {
                compose.runOnIdle { phase.intValue = frame }
                compose.waitForIdle()
                val after = compose.onRoot().captureToImage().asAndroidBitmap()
                val errors = samples.map { (x, y) ->
                    val expected = baseline.getPixel(x, y)
                    val actual = after.getPixel(x, y)
                    maxOf(
                        abs(android.graphics.Color.red(expected) - android.graphics.Color.red(actual)),
                        abs(android.graphics.Color.green(expected) - android.graphics.Color.green(actual)),
                        abs(android.graphics.Color.blue(expected) - android.graphics.Color.blue(actual)),
                    )
                }.sorted()
                // Small GPU filtering differences are allowed; a texture that
                // moves with the tile produces a large error across the mask.
                assertTrue("Wallpaper shifted in transformed frame $frame: $errors",
                    errors[errors.size / 2] <= 12)
            }
        } finally {
            compose.runOnIdle { StartPersonalization.setCustomWallpaperUri(context, previousUri) }
            fixture.delete()
        }
    }

    @Test fun importedPictureReplacesOldBitmapAndLeavesAccentOnlyMode() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        StartPersonalization.ensureLoaded(context)
        val previousUri = StartPersonalization.customWallpaperUri
        val mode = LauncherUiMode.PHONE_8
        val previousStyle = LauncherFeatureStore.backgroundStyle(context, mode)
        val fixtures = listOf(android.graphics.Color.RED, android.graphics.Color.BLUE).map { color ->
            File.createTempFile("wallpaper-import-", ".png", context.cacheDir).also { file ->
                val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(color)
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bitmap.recycle()
            }
        }
        try {
            compose.setContent {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    PhoneTilePicture(Modifier.fillMaxSize(), 0, 0f, 0f, 1f, 1f)
                }
            }
            compose.runOnIdle {
                LauncherFeatureStore.setBackgroundStyle(context, mode, PhoneBackgroundStyle.NO_WALLPAPER)
                StartPersonalization.importCustomWallpaper(context, Uri.fromFile(fixtures[0]), mode)
            }
            compose.waitUntil(15_000) {
                StartPersonalization.customWallpaperUri != previousUri &&
                    LauncherFeatureStore.backgroundStyle(context, mode) == PhoneBackgroundStyle.TILE_PICTURE
            }
            val firstUri = StartPersonalization.customWallpaperUri
            fun centerPixel(): Int {
                val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
                return bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)
            }
            compose.waitForIdle()
            val red = centerPixel()
            assertTrue("First imported image must be red", android.graphics.Color.red(red) > 100 &&
                android.graphics.Color.blue(red) < 30)
            compose.runOnIdle {
                StartPersonalization.importCustomWallpaper(context, Uri.fromFile(fixtures[1]), mode)
            }
            compose.waitUntil(15_000) {
                StartPersonalization.customWallpaperUri != firstUri
            }
            compose.waitForIdle()
            val blue = centerPixel()
            assertTrue("Second imported image must replace the red image",
                android.graphics.Color.blue(blue) > 60 && android.graphics.Color.red(blue) < 30)
        } finally {
            compose.runOnIdle {
                StartPersonalization.setCustomWallpaperUri(context, previousUri)
                LauncherFeatureStore.setBackgroundStyle(context, mode, previousStyle)
            }
            fixtures.forEach { it.delete() }
        }
    }

    @Test fun horizontalPanoramaKeepsPhotoInsideMovingTileAndFixedInWindow() =
        verifyHorizontalPanorama(false)

    @Test fun horizontalPanoramaParallaxMovesPhotoAtEightyPercentPageSpeed() =
        verifyHorizontalPanorama(true)

    private fun verifyHorizontalPanorama(parallax: Boolean) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        StartPersonalization.ensureLoaded(context)
        val previousUri = StartPersonalization.customWallpaperUri
        val fixture = File.createTempFile("panorama-photo-", ".png", context.cacheDir)
        val bitmap = Bitmap.createBitmap(128, 256, Bitmap.Config.ARGB_8888)
        for (y in 0 until bitmap.height) for (x in 0 until bitmap.width) {
            bitmap.setPixel(x, y, android.graphics.Color.rgb(
                60 + (x * 4 + y) % 180, 60 + (x + y * 3) % 180, 60 + (x * 3 + y * 2) % 180))
        }
        fixture.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val uri = Uri.fromFile(fixture).toString()
        val position = mutableFloatStateOf(0f)
        val reference = mutableStateOf(true)
        try {
            assertNotNull(LauncherImageCache.getOrDecode(context, uri))
            StartPersonalization.setCustomWallpaperUri(context, uri)
            compose.setContent {
                BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().background(Color.Black)) {
                    val viewportWidth = constraints.maxWidth
                    val width = maxWidth
                    val height = maxHeight
                    val viewportOrigin = remember { mutableStateOf(Offset.Zero) }
                    val pageSpace = remember(viewportWidth) {
                        TileWallpaperPageSpace {
                            viewportOrigin.value + Offset(
                                (-viewportWidth * position.floatValue).roundToInt().toFloat(), 0f)
                        }
                    }
                    Box(Modifier.fillMaxSize().onGloballyPositioned {
                        viewportOrigin.value = it.positionInWindow()
                    }) {
                    if (reference.value) {
                        PhoneTilePicture(Modifier.fillMaxSize(), 0, 0f, 0f, 1f, 1f)
                    } else {
                        // Exercise the actual placement and page-relative
                        // projection used by both phone modes.
                        Box(Modifier.fillMaxSize().panoramaPagePlacement {
                            (-viewportWidth * position.floatValue).roundToInt()
                        }.clipToBounds()) {
                            Box(Modifier.fillMaxSize().onGloballyPositioned {
                                pageSpace.coordinates = it
                            }) {
                            CompositionLocalProvider(
                                LocalTileWallpaperPageSpace provides pageSpace,
                                LocalTileWallpaperOffset provides {
                                    WallpaperParallax.panoramaOffset(parallax,
                                        (-viewportWidth * position.floatValue).roundToInt().toFloat())
                                },
                                LocalTileWallpaperRedraw provides { position.floatValue; Unit },
                            ) {
                                Box(Modifier.offset(x = width * .35f, y = height * .25f)
                                    .size(width * .5f, height * .35f)
                                    .testTag("panorama-photo-mask")) {
                                    PhoneTilePicture(Modifier.fillMaxSize(), 0, 0f, 0f, 1f, 1f)
                                }
                            }
                            }
                        }
                    }
                    }
                }
            }
            compose.waitForIdle()
            val baseline = compose.onRoot().captureToImage().asAndroidBitmap()
            compose.runOnIdle { reference.value = false }
            for (fraction in listOf(0f, .1f, .25f, .45f, .6f, 1f, .45f, .1f, 0f)) {
                compose.runOnIdle { position.floatValue = fraction }
                compose.waitForIdle()
                val frame = compose.onRoot().captureToImage().asAndroidBitmap()
                val y = (frame.height * .42f).roundToInt()
                // Samples well outside the moving tile must remain black.
                assertEquals("photo escaped into All Apps at $fraction",
                    android.graphics.Color.BLACK, frame.getPixel((frame.width * .95f).roundToInt(), y))
                if (fraction == 1f) {
                    assertEquals(android.graphics.Color.BLACK, frame.getPixel(frame.width / 2, y))
                    continue
                }
                val left = maxOf(0f, .35f - fraction)
                val right = .85f - fraction
                val x = (frame.width * (left + right) * .5f).roundToInt()
                // A leftward image translation means this mask reveals the
                // pixel originally to its right. The mask itself is unchanged.
                val originalX = if (parallax) (x - WallpaperParallax.panoramaOffset(
                    true, (-frame.width * fraction).roundToInt().toFloat()).x).roundToInt()
                    else x
                val expected = baseline.getPixel(originalX.coerceIn(0, baseline.width - 1), y)
                val actual = frame.getPixel(x, y)
                val error = maxOf(
                    abs(android.graphics.Color.red(expected) - android.graphics.Color.red(actual)),
                    abs(android.graphics.Color.green(expected) - android.graphics.Color.green(actual)),
                    abs(android.graphics.Color.blue(expected) - android.graphics.Color.blue(actual)),
                )
                assertTrue("incorrect wallpaper phase at $fraction, parallax=$parallax (error $error)", error <= 12)
            }
        } finally {
            compose.runOnIdle { StartPersonalization.setCustomWallpaperUri(context, previousUri) }
            fixture.delete()
        }
    }

    @Test fun scrollOffsetMovesWallpaperWithoutChangingTileProjection() {
        val tileToWindow = Matrix().apply { setScale(1.3f, .8f); postTranslate(60f, 35f) }
        val shader = Matrix()
        val offset = Offset(-64f, -32f)
        assertTrue(stationaryWallpaperShaderMatrix(shader, tileToWindow,
            160, 240, 320f, 480f, parallaxOffset = offset))
        val composed = Matrix().apply { setConcat(tileToWindow, shader) }
        val point = floatArrayOf(80f, 120f)
        composed.mapPoints(point)
        assertEquals(160f + offset.x, point[0], .03f)
        assertEquals(240f + offset.y, point[1], .03f)
    }

    @Test fun shaderCancelsNonUniformScaleAndPerspectiveInLaunchPanels() {
        val bitmapToWindow = Matrix().apply { setScale(2f, 2f); postTranslate(12f, 24f) }
        val from = floatArrayOf(0f, 0f, 200f, 0f, 200f, 140f, 0f, 140f)
        val transforms = listOf(
            Matrix().apply { setScale(1.6f, .72f); postTranslate(48f, 39f) },
            Matrix().apply { setRotate(28f, 100f, 70f); postTranslate(20f, 15f) },
            Matrix().apply {
                check(setPolyToPoly(from, 0,
                    floatArrayOf(36f, 42f, 152f, 8f, 235f, 154f, 18f, 173f), 0, 4))
            },
        )
        for (tileToWindow in transforms) {
            val shader = Matrix()
            assertTrue(stationaryWallpaperShaderMatrix(shader, tileToWindow,
                160, 240, 320f, 480f, 12f, 24f))
            val composed = Matrix().apply { setConcat(tileToWindow, shader) }
            val expected = floatArrayOf(0f, 0f, 30f, 50f, 80f, 90f, 150f, 230f)
            val actual = expected.copyOf()
            bitmapToWindow.mapPoints(expected)
            composed.mapPoints(actual)
            for (i in expected.indices) assertEquals(expected[i], actual[i], .03f)
        }
    }
}
