package com.flivoro.tile8auncher.ui.phone

import androidx.compose.ui.geometry.Offset
import com.flivoro.tile8auncher.data.TileSize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * The same two-dimensional gradient-noise structure used by DiscoLauncher's
 * perlin.js, with stable per-cell gradients in place of Math.random().
 *
 * Disco tileList.js samples noise at elapsedMs/(2000+hash %1000),
 * y=(hash %500) or y+1000, and multiplies by 1.5 * 10 CSS px.
 */
internal data class ClassicStartDrag(
    val tileId: String,
    val sourceIndex: Int,
    val targetIndex: Int,
    val topLeft: Offset,
    val mergeTargetIndex: Int? = null,
    val mergeProgress: Float = 0f,
)

internal object ClassicPhoneEditMotion {
    /** Nearest cell center including the original cell: small movements do not reorder. */
    fun dragTarget(slots: List<PhoneTileSlot>, source: Int, travel: Offset, step: Float): Int {
        val from = slots.getOrNull(source) ?: return source
        if (!step.isFinite() || step <= 0f || !travel.x.isFinite() || !travel.y.isFinite()) return source
        val x = (from.column + from.columns * .5f) * step + travel.x
        val y = (from.row + from.rows * .5f) * step + travel.y
        return slots.indices.minByOrNull { index ->
            val slot = slots[index]
            val dx = x - (slot.column + slot.columns * .5f) * step
            val dy = y - (slot.row + slot.rows * .5f) * step
            dx * dx + dy * dy
        } ?: source
    }

    /** Deliberate center-hover target for TIL's optional folder extension. */
    fun isCentered(slots: List<PhoneTileSlot>, source: Int, target: Int, travel: Offset, step: Float): Boolean {
        val from = slots.getOrNull(source) ?: return false
        val to = slots.getOrNull(target) ?: return false
        val dx = (from.column + from.columns * .5f - to.column - to.columns * .5f) * step + travel.x
        val dy = (from.row + from.rows * .5f - to.row - to.rows * .5f) * step + travel.y
        return kotlin.math.abs(dx) < to.columns * step * .32f &&
            kotlin.math.abs(dy) < to.rows * step * .32f
    }

    /** Speed rises smoothly near the viewport edges, independent of tile size. */
    fun edgeScrollVelocity(fingerY: Float, height: Float, density: Float): Float {
        if (!fingerY.isFinite() || !height.isFinite() || height <= 0f ||
            !density.isFinite() || density <= 0f) return 0f
        val edge = minOf(80f * density, height * .24f)
        val amount = when {
            fingerY < edge -> -((edge - fingerY) / edge).coerceIn(0f, 1f)
            fingerY > height - edge -> ((fingerY - (height - edge)) / edge).coerceIn(0f, 1f)
            else -> 0f
        }
        return amount * kotlin.math.abs(amount) * 1100f * density
    }

    /** Center region in original grid space; the preview holds that tile still. */
    fun folderTarget(slots: List<PhoneTileSlot>, source: Int, finger: Offset,
                     step: Float, gap: Float): Int? {
        if (!step.isFinite() || step <= 0f || !finger.x.isFinite() || !finger.y.isFinite()) return null
        return slots.indices.firstOrNull { index ->
            val slot = slots[index]
            val w = (slot.columns * step - gap).coerceAtLeast(1f)
            val h = (slot.rows * step - gap).coerceAtLeast(1f)
            index != source &&
                kotlin.math.abs(finger.x - (slot.column * step + w * .5f)) <= w * .36f &&
                kotlin.math.abs(finger.y - (slot.row * step + h * .5f)) <= h * .36f
        }
    }

    const val FOLDER_DWELL_MS = 500L
    fun folderHoverProgress(elapsedMillis: Long): Float =
        (elapsedMillis.coerceAtLeast(0L) / FOLDER_DWELL_MS.toFloat()).coerceIn(0f, 1f)

    /** Preview packed locations by original tile identity; persistence happens only on release. */
    fun previewSlots(sizes: List<TileSize>, columns: Int, source: Int, target: Int): List<PhoneTileSlot> {
        if (source !in sizes.indices || target !in sizes.indices || source == target)
            return packPhoneTiles(sizes, columns)
        val order = sizes.indices.toMutableList()
        order.add(target, order.removeAt(source))
        val packed = packPhoneTiles(order.map { sizes[it] }, columns)
        return sizes.indices.map { original -> packed[order.indexOf(original)] }
    }

    private fun tileHash(name: String, limit: Int): Int {
        var hash = 0
        name.forEach { hash = hash * 31 + it.code }
        return (hash.toLong().and(0xffffffffL) % limit).toInt()
    }

    private fun smooth(t: Double): Double =
        t * t * t * (t * (t * 6.0 - 15.0) + 10.0)

    private fun gradientDot(x: Double, y: Double, vx: Int, vy: Int, seed: Int): Double {
        var n = vx * 374761393 + vy * 668265263 + seed * 362437
        n = (n xor (n ushr 13)) * 1274126177
        n = n xor (n ushr 16)
        val angle = ((n.toLong() and 0xffffffffL).toDouble() / 4294967296.0) * 2.0 * PI
        return (x - vx) * cos(angle) + (y - vy) * sin(angle)
    }

    private fun noise(x: Double, y: Double, seed: Int): Double {
        val x0 = floor(x).toInt()
        val y0 = floor(y).toInt()
        val sx = smooth(x - x0)
        val sy = smooth(y - y0)
        val tl = gradientDot(x, y, x0, y0, seed)
        val tr = gradientDot(x, y, x0 + 1, y0, seed)
        val bl = gradientDot(x, y, x0, y0 + 1, seed)
        val br = gradientDot(x, y, x0 + 1, y0 + 1, seed)
        val top = tl + sx * (tr - tl)
        val bottom = bl + sx * (br - bl)
        return top + sy * (bottom - top)
    }

    fun wobble(tileId: String, elapsedMs: Float, vertical: Boolean): Float {
        val speed = 2000 + tileHash(tileId, 1000)
        val row = tileHash(tileId, 500) + if (vertical) 1000 else 0
        return (15.0 * noise(elapsedMs.toDouble() / speed, row.toDouble(), 89)).toFloat()
    }
}
