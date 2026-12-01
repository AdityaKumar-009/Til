package com.flivoro.tile8auncher.ui.phone

import kotlin.math.abs

/** One signed page coordinate shared by the gesture, settle and wallpaper. */
internal object PhonePanoramaPolicy {
    private const val DISTANCE_THRESHOLD = .30f
    private const val MIN_FLING_TRAVEL = .035f
    private const val FLING_DP_PER_SECOND = 600f

    fun advance(progress: Float, deltaX: Float, viewportWidth: Float): Float {
        val p = progress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        if (!deltaX.isFinite() || !viewportWidth.isFinite() || viewportWidth <= 0f) return p
        return (p - deltaX / viewportWidth).coerceIn(0f, 1f)
    }

    fun destination(startedOnApps: Boolean, progress: Float, velocityDpPerSecond: Float): Boolean {
        val p = progress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: return startedOnApps
        val v = velocityDpPerSecond.takeIf { it.isFinite() } ?: 0f
        // A substantial swipe is decisive, even when the last sample jitters
        // or the user holds the finger still before release. Short swipes may
        // still commit if the measured fling agrees with their direction.
        return if (startedOnApps) {
            !(1f - p >= DISTANCE_THRESHOLD ||
                (1f - p >= MIN_FLING_TRAVEL && v >= FLING_DP_PER_SECOND))
        } else {
            p >= DISTANCE_THRESHOLD ||
                (p >= MIN_FLING_TRAVEL && v <= -FLING_DP_PER_SECOND)
        }
    }
}
