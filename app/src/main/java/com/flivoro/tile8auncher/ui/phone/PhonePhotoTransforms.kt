package com.flivoro.tile8auncher.ui.phone

import android.graphics.Matrix
import kotlin.math.cos
import kotlin.math.sin

/** Shared forward transforms for the tile mask and inverse wallpaper sampling. */
internal class PhonePhotoTransforms {
    var story: ((Float, Float) -> Matrix)? = null
    var press: ((Float, Float) -> Matrix)? = null
}

internal fun phonePhotoPlane(
    width: Float, height: Float,
    scale: Float = 1f,
    rotationX: Float = 0f, rotationY: Float = 0f, rotationZ: Float = 0f,
    pivotX: Float = .5f, pivotY: Float = .5f,
    translationX: Float = 0f, translationY: Float = 0f,
    cameraDistance: Float = 900f,
    scaleY: Float = scale,
): Matrix {
    val px = width * pivotX
    val py = height * pivotY
    val matrix = Matrix()
    if (rotationX == 0f && rotationY == 0f && rotationZ == 0f) {
        matrix.setScale(scale, scaleY, px, py)
        matrix.postTranslate(translationX, translationY)
        return matrix
    }
    val radians = (Math.PI / 180).toFloat()
    val cx = cos(rotationX * radians); val sx = sin(rotationX * radians)
    val cy = cos(rotationY * radians); val sy = sin(rotationY * radians)
    val cz = cos(rotationZ * radians); val sz = sin(rotationZ * radians)
    val source = floatArrayOf(0f, 0f, width, 0f, width, height, 0f, height)
    val target = FloatArray(8)
    for (i in 0..3) {
        val x = (source[i * 2] - px) * scale
        val y = (source[i * 2 + 1] - py) * scaleY
        val ry = y * cx
        val rz = y * sx
        val rx = x * cy + rz * sy
        val z = -x * sy + rz * cy
        val perspective = cameraDistance / (cameraDistance - z).coerceAtLeast(1f)
        target[i * 2] = px + translationX + (rx * cz - ry * sz) * perspective
        target[i * 2 + 1] = py + translationY + (rx * sz + ry * cz) * perspective
    }
    if (!matrix.setPolyToPoly(source, 0, target, 0, 4)) matrix.reset()
    return matrix
}


/** Android preConcat composes outer-to-inner in drawing order. The photo
 * is sampled with the exact inverse of that complete moving mask. */
internal fun inversePhonePhotoProjection(vararg layers: Matrix?): Matrix? {
    val forward = Matrix()
    layers.forEach { layer -> if (layer != null) forward.preConcat(layer) }
    return Matrix().takeIf { forward.invert(it) }
}
