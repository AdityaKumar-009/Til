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


/** Full-image editor coordinates. The rectangle is derived from the exact
 * export geometry, so dragging a selection never discards hidden pixels. */
internal data class WallpaperCropSelection(
    val imageLeft: Float, val imageTop: Float, val imageWidth: Float, val imageHeight: Float,
    val left: Float, val top: Float, val width: Float, val height: Float,
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
}

internal fun wallpaperCropSelection(
    sourceWidth: Float, sourceHeight: Float, stageWidth: Float, stageHeight: Float,
    aspect: Float, spec: WallpaperCropSpec,
): WallpaperCropSelection {
    val sw = sourceWidth.coerceAtLeast(1f)
    val sh = sourceHeight.coerceAtLeast(1f)
    val w = stageWidth.coerceAtLeast(1f)
    val h = stageHeight.coerceAtLeast(1f)
    val ratio = aspect.coerceIn(.1f, 10f)
    if (spec.fit) {
        val ch = min(h, w / ratio)
        val cw = ch * ratio
        val x = (w - cw) / 2f
        val y = (h - ch) / 2f
        val frame = wallpaperCropFrame(sw, sh, cw, ch, spec)
        return WallpaperCropSelection(x + frame.left, y + frame.top, frame.width, frame.height,
            x, y, cw, ch)
    }
    val imageScale = min(w / sw, h / sh)
    val iw = sw * imageScale
    val ih = sh * imageScale
    val ix = (w - iw) / 2f
    val iy = (h - ih) / 2f
    // Use a real positive reference viewport: wallpaperCropFrame clamps
    // each dimension to at least one pixel. A ratio x 1 viewport silently
    // becomes square for portrait ratios below 1.
    val referenceHeight = 1000f
    val referenceWidth = ratio * referenceHeight
    val frame = wallpaperCropFrame(sw, sh, referenceWidth, referenceHeight, spec)
    val factor = iw / frame.width
    return WallpaperCropSelection(ix, iy, iw, ih,
        ix - frame.left * factor, iy - frame.top * factor,
        referenceWidth * factor, referenceHeight * factor)
}

internal fun moveWallpaperCropSelection(
    spec: WallpaperCropSpec, selection: WallpaperCropSelection, dx: Float, dy: Float,
): WallpaperCropSpec {
    if (spec.fit) return spec
    val ox = ((selection.imageWidth - selection.width) / 2f).coerceAtLeast(0f)
    val oy = ((selection.imageHeight - selection.height) / 2f).coerceAtLeast(0f)
    return spec.copy(
        panX = if (ox > .001f) (spec.panX - dx / ox).coerceIn(-1f, 1f) else 0f,
        panY = if (oy > .001f) (spec.panY - dy / oy).coerceIn(-1f, 1f) else 0f,
    )
}
