package com.flivoro.tile8auncher

/** Classify only the tiny in-memory central window sample. No capture is saved.
 * Require consecutive missing frames, try a composition rebuild once, then
 * allow one rate-limited Activity recreation rather than an endless loop. */
internal class LauncherFrameHealth {
    enum class Action { RETRY, REBUILD, RECREATE, STOP }
    private var failures = 0

    fun reset() { failures = 0 }

    fun missingFrame(): Action = when (++failures) {
        1, 3 -> Action.RETRY
        2 -> Action.REBUILD
        4 -> Action.RECREATE
        else -> Action.STOP
    }

    companion object {
        fun isNearBlack(pixels: IntArray): Boolean {
            if (pixels.isEmpty()) return false
            val visible = pixels.count { color ->
                maxOf((color ushr 16) and 255, (color ushr 8) and 255, color and 255) > 24
            }
            // Isolated touch indicators and a few stray pixels do not count
            // as a workspace. Even a small actual tile normally exceeds 1%.
            return visible * 100 < pixels.size
        }
    }
}
