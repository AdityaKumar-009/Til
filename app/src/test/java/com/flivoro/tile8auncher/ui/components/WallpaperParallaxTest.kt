package com.flivoro.tile8auncher.ui.components

import kotlin.math.abs
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperParallaxTest {
    @Test fun fullScreenDimTracksLivePanoramaAndClampsAtBothEnds() {
        assertEquals(0f, WallpaperParallax.panoramaDimAlpha(0f), 0f)
        assertEquals(.11f, WallpaperParallax.panoramaDimAlpha(.5f), .0001f)
        assertEquals(.22f, WallpaperParallax.panoramaDimAlpha(1f), .0001f)
        assertEquals(0f, WallpaperParallax.panoramaDimAlpha(-1f), 0f)
        assertEquals(.22f, WallpaperParallax.panoramaDimAlpha(2f), .0001f)
        assertEquals(0f, WallpaperParallax.panoramaDimAlpha(Float.NaN), 0f)
        for (step in 100 downTo 0) {
            assertEquals(.22f * step / 100f,
                WallpaperParallax.panoramaDimAlpha(step / 100f), .0001f)
        }
    }

    @Test fun panoramaWallpaperTracksTheSameDirectionAtEightyPercentSpeed() {
        for (width in listOf(360f, 1080f, 2400f)) {
            var previous = Offset.Zero
            for (step in 0..100) {
                val displacement = -width * step / 100f
                val actual = WallpaperParallax.panoramaOffset(true, displacement)
                assertEquals(displacement * .80f, actual.x, .001f)
                assertEquals(0f, actual.y, 0f)
                assertTrue(actual.x <= previous.x)
                assertEquals(Offset.Zero, WallpaperParallax.panoramaOffset(false, displacement))
                val bothAxes = actual + WallpaperParallax.tilePlaneOffset(true, 1000f, true)
                assertEquals(actual.x, bothAxes.x, 0f)
                assertEquals(-80f, bothAxes.y, 0f)
                previous = actual
            }
            // Reversing the swipe retraces exactly the same path.
            for (step in 100 downTo 0) {
                assertEquals(-width * step / 100f * .80f,
                    WallpaperParallax.panoramaOffset(true, -width * step / 100f).x, .001f)
            }
        }
        assertEquals(Offset(80f, 0f), WallpaperParallax.panoramaOffset(true, 100f))
        assertEquals(Offset.Zero, WallpaperParallax.panoramaOffset(true, Float.NaN))
    }

    @Test fun phoneParallaxMovesOnlyVerticallyAndHonorsTheToggle() {
        assertEquals(Offset(0f, -80f), WallpaperParallax.tilePlaneOffset(true, 1000f, true))
        assertEquals(Offset.Zero, WallpaperParallax.tilePlaneOffset(false, 1000f, true))
        assertEquals(Offset.Zero, WallpaperParallax.tilePlaneOffset(true, Float.NaN, true))
    }

    @Test fun desktopParallaxMovesOnlyHorizontallyAndHonorsTheToggle() {
        // Negative legacy offsets bypass the process-global interaction track.
        assertEquals(Offset(80f, 0f), WallpaperParallax.tilePlaneOffset(true, -1000f, false))
        assertEquals(Offset.Zero, WallpaperParallax.tilePlaneOffset(false, 1000f, false))
    }

    @Test
    fun translationIsLinearForTheWholeScrollRange() {
        val first = WallpaperParallax.translationX(
            scrollOffsetPx = 1_000f,
            rate = WallpaperParallax.RIBBON_RATE,
            viewportWidthPx = 1_000f,
            maxTravelFraction = WallpaperParallax.RIBBON_RATE,
        )
        val second = WallpaperParallax.translationX(
            scrollOffsetPx = 2_000f,
            rate = WallpaperParallax.RIBBON_RATE,
            viewportWidthPx = 1_000f,
            maxTravelFraction = WallpaperParallax.RIBBON_RATE,
        )

        assertEquals(-65f, first, 0f)
        assertEquals(-130f, second, 0f)
        assertEquals(first, second - first, 0f)
    }

    @Test
    fun layersMoveInTheSameDirectionAtDifferentRates() {
        val scroll = 1_000f

        val glow = WallpaperParallax.translationX(scroll, WallpaperParallax.GLOW_RATE)
        val ribbon = WallpaperParallax.translationX(scroll, WallpaperParallax.RIBBON_RATE)
        val highlight = WallpaperParallax.translationX(scroll, WallpaperParallax.HIGHLIGHT_RATE)

        assertTrue(glow < 0f)
        assertTrue(abs(glow) < abs(ribbon))
        assertTrue(abs(ribbon) < abs(highlight))
    }

    @Test
    fun nonFiniteInputDoesNotPoisonGraphicsLayer() {
        assertEquals(0f, WallpaperParallax.translationX(Float.NaN, 0.1f), 0f)
        assertEquals(0f, WallpaperParallax.translationX(Float.POSITIVE_INFINITY, 0.1f), 0f)
        assertEquals(0f, WallpaperParallax.translationX(100f, Float.NaN), 0f)
        assertEquals(0f, WallpaperParallax.wrapTranslationX(Float.NaN, 100f), 0f)
    }

    @Test
    fun farScrollDoesNotSlowOrStop() {
        val far = WallpaperParallax.translationX(
            scrollOffsetPx = 100_000f,
            rate = WallpaperParallax.HIGHLIGHT_RATE,
        )

        assertEquals(-11_000f, far, 0.01f)
        assertTrue(abs(far) > 1_000f)
    }

    @Test
    fun repeatedPhaseWrapsAtTheArtworkPeriod() {
        val period = 2_000f

        assertEquals(
            WallpaperParallax.wrapTranslationX(0f, period),
            WallpaperParallax.wrapTranslationX(period, period),
            0f,
        )
        assertEquals(
            WallpaperParallax.wrapTranslationX(0f, period),
            WallpaperParallax.wrapTranslationX(-period, period),
            0f,
        )
    }

    @Test
    fun portraitCoverPreservesArtworkAspectRatio() {
        val transform = WallpaperParallax.coverTransform(
            bitmapWidthPx = 2_560f,
            bitmapHeightPx = 1_920f,
            viewportWidthPx = 1_080f,
            viewportHeightPx = 2_400f,
        )

        assertEquals(1.25f, transform.scale, 0.0001f)
        assertEquals(3_200f, transform.renderedWidth, 0.01f)
        assertEquals(2_400f, transform.renderedHeight, 0.01f)
        assertEquals(-1_060f, transform.offsetX, 0.01f)
        assertEquals(0f, transform.offsetY, 0.01f)
        assertEquals(
            2_560f / 1_920f,
            transform.renderedWidth / transform.renderedHeight,
            0.0001f,
        )
    }

    @Test
    fun centeredBackingLayerTargetsMiddleViewportWithoutChangingScale() {
        val transform = WallpaperParallax.coverTransform(
            bitmapWidthPx = 2_560f,
            bitmapHeightPx = 1_920f,
            viewportWidthPx = 1_080f,
            viewportHeightPx = 2_400f,
            viewportCenterXPx = 1_620f,
        )

        assertEquals(20f, transform.offsetX, 0.01f)
        assertEquals(1_620f, transform.offsetX + transform.renderedWidth / 2f, 0.01f)
    }
}
