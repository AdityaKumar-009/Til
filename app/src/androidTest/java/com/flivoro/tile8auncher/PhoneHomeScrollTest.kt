package com.flivoro.tile8auncher

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.flivoro.tile8auncher.data.AppsRepository
import com.flivoro.tile8auncher.data.TileModel
import com.flivoro.tile8auncher.data.TileSize
import com.flivoro.tile8auncher.features.LauncherUiMode
import com.flivoro.tile8auncher.features.LauncherFeatureStore
import com.flivoro.tile8auncher.ui.phone.PhoneLauncherSurface
import com.flivoro.tile8auncher.ui.phone.PhoneLayoutStore
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class PhoneHomeScrollTest {
    @get:Rule val compose = createComposeRule()

    @Test fun classicRepeatedHomeAnimatesToZero() = checkScroll(LauncherUiMode.PHONE_8)
    @Test fun mobileRepeatedHomeAnimatesToZero() = checkScroll(LauncherUiMode.MOBILE_10)

    private fun checkScroll(mode: LauncherUiMode) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val tiles = List(60) { index ->
            TileModel(id = "home_scroll_fixture_$index", title = "Tile $index",
                colorValue = 0xff0078d7, iconGlyph = "A", size = TileSize.MEDIUM)
        }
        val oldOrder = PhoneLayoutStore.order(context, mode, emptyList())
        PhoneLayoutStore.saveOrder(context, mode, tiles.map { it.id })
        LauncherFeatureStore.setPhoneSmallColumns(context, mode, 4)
        val request = mutableIntStateOf(0)
        val enabled = mutableStateOf(true)
        val completed = AtomicInteger(0)
        val position = AtomicInteger(0)
        val repo = AppsRepository(context)
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                MaterialTheme {
                    PhoneLauncherSurface(mode = mode, tiles = tiles, sections = emptyList(),
                        appsRepository = repo, homeRequest = 0, entranceRequest = 0,
                        launchingTileId = null, isLaunching = false, interactionEnabled = enabled.value,
                        wallpaperStyle = 0, homeScrollRequest = request.intValue,
                        onHomeScrollCompleted = { completed.set(it) },
                        onWallpaperScrollOffsetChanged = { position.set(it.toInt()) },
                        onLaunch = { _, _, _ -> }, onExitFinished = {},
                        onOpenSettings = {}, onOpenAppInfo = {})
                }
            }
            compose.mainClock.advanceTimeBy(2500)
            compose.onRoot().performTouchInput {
                swipe(Offset(width * .5f, height * .8f),
                    Offset(width * .5f, height * .25f), 500)
            }
            compose.mainClock.advanceTimeBy(1800)
            compose.waitForIdle()
            val before = position.get()
            assertTrue("Fixture must be scrolled before HOME", before > 100)
            compose.runOnIdle { request.intValue++ }
            compose.mainClock.advanceTimeBy(100)
            compose.waitForIdle()
            assertTrue("HOME must animate rather than snap", position.get() in 1 until before)
            repeat(3) {
                compose.runOnIdle { request.intValue++ }
                compose.mainClock.advanceTimeBy(32)
            }
            compose.mainClock.advanceTimeBy(850)
            compose.waitForIdle()
            assertEquals("Repeated HOME must reach the true origin", 0, position.get())
            compose.runOnIdle { request.intValue++ }
            compose.mainClock.advanceTimeBy(350)
            compose.waitForIdle()
            assertEquals("HOME at origin must remain settled", 0, position.get())
            assertEquals(request.intValue, completed.get())

            // Reproduce a lifecycle/launch gate interrupting the animation.
            // The old finally block consumed this request despite nonzero scroll.
            compose.onRoot().performTouchInput {
                swipe(Offset(width * .5f, height * .8f),
                    Offset(width * .5f, height * .25f), 500)
            }
            compose.mainClock.advanceTimeBy(1800)
            compose.waitForIdle()
            assertTrue(position.get() > 100)
            val beforeInterruptedRequest = completed.get()
            compose.runOnIdle { request.intValue++ }
            compose.mainClock.advanceTimeBy(80)
            compose.runOnIdle { enabled.value = false }
            compose.mainClock.advanceTimeBy(100)
            compose.waitForIdle()
            assertTrue("Interrupted scroll must still be away from origin", position.get() > 0)
            assertEquals("Cancelled animation must not acknowledge HOME",
                beforeInterruptedRequest, completed.get())
            compose.runOnIdle { request.intValue++ }
            compose.mainClock.advanceTimeBy(100)
            compose.runOnIdle { enabled.value = true }
            compose.mainClock.advanceTimeBy(1100)
            compose.waitForIdle()
            assertEquals("Pending HOME must retry when interaction resumes", 0, position.get())
            assertEquals(request.intValue, completed.get())
        } finally {
            PhoneLayoutStore.saveOrder(context, mode, oldOrder)
        }
    }
}
