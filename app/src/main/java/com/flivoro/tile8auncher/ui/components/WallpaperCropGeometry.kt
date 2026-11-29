package com.flivoro.tile8auncher.ui.components

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Normalized pan keeps preview and full-resolution export identical. */
internal data class WallpaperCropSpec(
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val fit: Boolean = false,
)

internal data class WallpaperCropFrame(val left: Float, val top: Float,
    val width: Float, val height: Float, val overflowX: Float, val overflowY: Float)

internal fun wallpaperCropFrame(
    sourceWidth: Float, sourceHeight: Float,
    viewportWidth: Float, viewportHeight: Float,
    spec: WallpaperCropSpec,
): WallpaperCropFrame {
    val sw = sourceWidth.coerceAtLeast(1f)
    val sh = sourceHeight.coerceAtLeast(1f)
    val vw = viewportWidth.coerceAtLeast(1f)
    val vh = viewportHeight.coerceAtLeast(1f)
    val scale = if (spec.fit) min(vw / sw, vh / sh)
        else max(vw / sw, vh / sh) * spec.zoom.coerceIn(1f, 6f)
    val width = sw * scale
    val height = sh * scale
    val ox = ((width - vw) / 2f).coerceAtLeast(0f)
    val oy = ((height - vh) / 2f).coerceAtLeast(0f)
    return WallpaperCropFrame(
        (vw - width) / 2f + if (spec.fit) 0f else ox * spec.panX.coerceIn(-1f, 1f),
        (vh - height) / 2f + if (spec.fit) 0f else oy * spec.panY.coerceIn(-1f, 1f),
        width, height, ox, oy)
}

internal fun wallpaperCropOutputSize(aspect: Float, maxSide: Int): Pair<Int, Int> {
    val ratio = aspect.takeIf { it.isFinite() && it > 0f }?.coerceIn(.1f, 10f) ?: 1f
    val side = maxSide.coerceAtLeast(1)
    return if (ratio >= 1f) side to (side / ratio).roundToInt().coerceAtLeast(1)
    else (side * ratio).roundToInt().coerceAtLeast(1) to side
}
