package com.flivoro.tile8auncher.ui.components

import kotlin.math.max
import androidx.compose.ui.geometry.Offset

/**
 * Scroll-to-translation and crop math for Windows-style Start wallpaper layers.
 *
 * Windows' depth effect is a continuous, slower horizontal track behind the Start content. Keep
 * the source position linear and never modulo-wrap the moving layer itself: wrapping a live layer
 * creates a visible phase jump when the viewport crosses the artificial period.
 */
internal object WallpaperParallax {
    const val GLOW_RATE = 0.025f
    const val RIBBON_RATE = 0.065f
    const val HIGHLIGHT_RATE = 0.11f
    const val IMAGE_RATE = 0.08f
    // Follow 80% of the phone page's horizontal travel while preserving a
    // 20% relative depth difference. Vertical scrolling retains IMAGE_RATE.
    const val PANORAMA_RATE = .80f
    const val PANORAMA_DIM_ALPHA = .40f

    /** Extra black scrim on full-screen wallpaper, driven by the live page. */
    fun panoramaDimAlpha(progress: Float): Float =
        (progress.takeIf { it.isFinite() } ?: 0f).coerceIn(0f, 1f) * PANORAMA_DIM_ALPHA

    /** Same signed displacement as the page, at a fraction of its speed. */
    fun panoramaOffset(enabled: Boolean, pageTranslationPx: Float): Offset =
        if (enabled && pageTranslationPx.isFinite())
            Offset(pageTranslationPx * PANORAMA_RATE, 0f)
        else Offset.Zero

    // Phone scrolling is independent of Desktop's horizontal scroll world.
    fun tilePlaneOffset(enabled: Boolean, scrollOffsetPx: Float, vertical: Boolean): Offset {
        if (!enabled || !scrollOffsetPx.isFinite()) return Offset.Zero
        return if (vertical) Offset(0f, -scrollOffsetPx * IMAGE_RATE)
        else Offset(translationX(scrollOffsetPx, IMAGE_RATE), 0f)
    }

    private const val FALLBACK_VIEWPORT_WIDTH_PX = 1080f
    private const val FALLBACK_MAX_TRAVEL = 0.20f

    data class CoverTransform(
        val scale: Float,
        val offsetX: Float,
        val offsetY: Float,
        val renderedWidth: Float,
        val renderedHeight: Float,
    )

    /** Returns the unbounded, constant-rate translation for the one shared wallpaper world. */
    @Suppress("UNUSED_PARAMETER")
    fun translationX(
        scrollOffsetPx: Float,
        rate: Float,
        viewportWidthPx: Float = FALLBACK_VIEWPORT_WIDTH_PX,
        maxTravelFraction: Float = FALLBACK_MAX_TRAVEL,
    ): Float {
        val legacyOffset = scrollOffsetPx.takeIf { it.isFinite() } ?: 0f
        val safeOffset = SharedWallpaperScroll.effectiveOffset(legacyOffset)
        val safeRate = rate.takeIf { it.isFinite() } ?: 0f
        val rawTranslation = -safeOffset * safeRate
        return rawTranslation.takeIf { it.isFinite() } ?: 0f
    }

    /**
     * Legacy phase helper kept for compatibility/tests. Rendering no longer uses this value for a
     * moving layer; it is useful only for artwork that is intrinsically periodic.
     */
    fun repeatingTranslationX(
        scrollOffsetPx: Float,
        rate: Float,
        repeatPeriodPx: Float,
    ): Float = wrapTranslationX(
        linearTranslationPx = translationX(scrollOffsetPx, rate),
        repeatPeriodPx = repeatPeriodPx,
    )

    fun wrapTranslationX(
        linearTranslationPx: Float,
        repeatPeriodPx: Float,
    ): Float {
        val safeTranslation = linearTranslationPx.takeIf { it.isFinite() } ?: 0f
        val safePeriod = repeatPeriodPx.takeIf { it.isFinite() && it > 0f } ?: return 0f
        val halfPeriod = safePeriod.toDouble() / 2.0
        val period = safePeriod.toDouble()
        val wrapped = ((safeTranslation.toDouble() + halfPeriod) % period + period) % period -
            halfPeriod
        return wrapped.toFloat().takeIf { it.isFinite() } ?: 0f
    }

    /**
     * Aspect-preserving center-crop transform for one viewport.
     *
     * The returned X center can be moved into the middle panel of a wider backing layer. This is
     * what lets portrait phones show the same artwork geometry as landscape instead of stretching
     * a 4:3 Windows asset independently on X and Y.
     */
    fun coverTransform(
        bitmapWidthPx: Float,
        bitmapHeightPx: Float,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        viewportCenterXPx: Float = viewportWidthPx / 2f,
    ): CoverTransform {
        val bitmapWidth = bitmapWidthPx.takeIf { it.isFinite() && it > 0f } ?: 1f
        val bitmapHeight = bitmapHeightPx.takeIf { it.isFinite() && it > 0f } ?: 1f
        val viewportWidth = viewportWidthPx.takeIf { it.isFinite() && it > 0f } ?: 1f
        val viewportHeight = viewportHeightPx.takeIf { it.isFinite() && it > 0f } ?: 1f
        val centerX = viewportCenterXPx.takeIf { it.isFinite() } ?: viewportWidth / 2f

        val scale = max(viewportWidth / bitmapWidth, viewportHeight / bitmapHeight)
        val renderedWidth = bitmapWidth * scale
        val renderedHeight = bitmapHeight * scale
        return CoverTransform(
            scale = scale,
            offsetX = centerX - renderedWidth / 2f,
            offsetY = (viewportHeight - renderedHeight) / 2f,
            renderedWidth = renderedWidth,
            renderedHeight = renderedHeight,
        )
    }
}
