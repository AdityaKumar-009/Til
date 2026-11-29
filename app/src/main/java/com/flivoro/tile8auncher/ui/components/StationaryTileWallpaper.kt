package com.flivoro.tile8auncher.ui.components

import android.graphics.Matrix
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import kotlin.math.max

/** Draw-phase state reads shared by source tiles and launch overlays. */
internal val LocalTileWallpaperRedraw = staticCompositionLocalOf<() -> Unit> { {} }

// One scroll-only offset shared by Start and launch overlays.
internal val LocalTileWallpaperOffset = staticCompositionLocalOf<() -> Offset> { { Offset.Zero } }

/** A native canvas-projected launch face supplies its exact absolute transform. */
internal val LocalTileWallpaperWindowProjection =
    staticCompositionLocalOf<((Float, Float) -> Matrix?)?> { null }

internal class TileWallpaperRedraw {
    var frame: (() -> Unit)? = null
}

internal fun wallpaperWindowCorners(coordinates: LayoutCoordinates): List<Offset> {
    if (!coordinates.isAttached) return emptyList()
    val w = coordinates.size.width.toFloat()
    val h = coordinates.size.height.toFloat()
    if (w <= 0f || h <= 0f) return emptyList()
    return listOf(Offset.Zero, Offset(w, 0f), Offset(w, h), Offset(0f, h))
        .map(coordinates::localToWindow)
        .takeIf { points -> points.all { it.x.isFinite() && it.y.isFinite() } }
        ?: emptyList()
}

internal fun wallpaperWindowMatrix(coordinates: LayoutCoordinates): Matrix? {
    val corners = wallpaperWindowCorners(coordinates)
    if (corners.size != 4) return null
    val w = coordinates.size.width.toFloat()
    val h = coordinates.size.height.toFloat()
    val from = floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h)
    val to = FloatArray(8) { index ->
        val corner = corners[index / 2]
        if (index % 2 == 0) corner.x else corner.y
    }
    return Matrix().takeIf { it.setPolyToPoly(from, 0, to, 0, 4) }
}

/** Canvas transforms live outside Compose's layout transform. Conjugate an
 * outer manual transform into window coordinates before applying it to a
 * descendant's actual (possibly pressed/rotated) layout transform. */
internal class TileWallpaperCanvasTransform {
    var coordinates: LayoutCoordinates? = null
    var projection: ((Float, Float) -> Matrix?)? = null

    fun applyTo(localToWindow: Matrix) {
        val layout = coordinates?.takeIf { it.isAttached } ?: return
        val outer = wallpaperWindowMatrix(layout) ?: return
        val manual = projection?.invoke(layout.size.width.toFloat(), layout.size.height.toFloat()) ?: return
        val inverse = Matrix()
        if (!outer.invert(inverse)) return
        val adjustment = Matrix()
        adjustment.setConcat(outer, manual)
        adjustment.preConcat(inverse)
        localToWindow.postConcat(adjustment)
    }
}

/** Bitmap -> fixed window cover plane -> inverse moving tile. The shader
 * matrix is the only inverse; the tile's local rectangular mask stays intact. */
internal fun stationaryWallpaperShaderMatrix(
    result: Matrix,
    localToWindow: Matrix,
    bitmapWidth: Int, bitmapHeight: Int,
    planeWidth: Float, planeHeight: Float,
    originX: Float = 0f, originY: Float = 0f,
    parallaxOffset: Offset = Offset.Zero,
): Boolean {
    if (bitmapWidth <= 0 || bitmapHeight <= 0 || planeWidth <= 0f || planeHeight <= 0f) return false
    val windowToLocal = Matrix()
    if (!localToWindow.invert(windowToLocal)) return false
    val cover = max(planeWidth / bitmapWidth, planeHeight / bitmapHeight)
    val bitmapToWindow = Matrix().apply {
        setScale(cover, cover)
        val x = WallpaperParallax.wrapTranslationX(parallaxOffset.x, bitmapWidth * cover * 2f)
        val y = WallpaperParallax.wrapTranslationX(parallaxOffset.y, bitmapHeight * cover * 2f)
        postTranslate(originX + (planeWidth - bitmapWidth * cover) * .5f + x,
            originY + (planeHeight - bitmapHeight * cover) * .5f + y)
    }
    result.setConcat(windowToLocal, bitmapToWindow)
    return true
}
