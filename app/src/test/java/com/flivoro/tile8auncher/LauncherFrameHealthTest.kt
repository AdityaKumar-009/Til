package com.flivoro.tile8auncher

import org.junit.Assert.*
import org.junit.Test

class LauncherFrameHealthTest {
    @Test fun trueBlackWithSparseTouchIndicatorIsNotAWorkspace() {
        val pixels = IntArray(48 * 80) { 0xff000000.toInt() }
        repeat(12) { pixels[100 + it] = 0xffffffff.toInt() }
        assertTrue(LauncherFrameHealth.isNearBlack(pixels))
    }

    @Test fun smallVisibleTileAndDarkWallpaperAreNotBlank() {
        val pixels = IntArray(48 * 80) { 0xff080808.toInt() }
        repeat(80) { pixels[180 + it] = 0xff5427a0.toInt() }
        assertFalse(LauncherFrameHealth.isNearBlack(pixels))
        assertFalse(LauncherFrameHealth.isNearBlack(intArrayOf()))
    }

    @Test fun recoveryIsBoundedAndRequiresConsecutiveFailures() {
        val health = LauncherFrameHealth()
        assertEquals(LauncherFrameHealth.Action.RETRY, health.missingFrame())
        health.reset()
        assertEquals(LauncherFrameHealth.Action.RETRY, health.missingFrame())
        assertEquals(LauncherFrameHealth.Action.REBUILD, health.missingFrame())
        assertEquals(LauncherFrameHealth.Action.RETRY, health.missingFrame())
        assertEquals(LauncherFrameHealth.Action.RECREATE, health.missingFrame())
        repeat(10) { assertEquals(LauncherFrameHealth.Action.STOP, health.missingFrame()) }
        health.reset()
        assertEquals(LauncherFrameHealth.Action.RETRY, health.missingFrame())
    }
}
