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
        val navigationRequest = mutableIntStateOf(0)
        val enabled = mutableStateOf(true)
        val position = AtomicInteger(0)
        val repo = AppsRepository(context)
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                MaterialTheme {
                    PhoneLauncherSurface(mode = mode, tiles = tiles, sections = emptyList(),
                        appsRepository = repo, homeRequest = navigationRequest.intValue, entranceRequest = 0,
                        launchingTileId = null, isLaunching = false, interactionEnabled = enabled.value,
                        wallpaperStyle = 0, homeScrollRequest = request.intValue,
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
            // Keep pressing HOME throughout the original animation window.
            // A restart-on-press implementation cannot finish within this deadline.
            var previousOffset = position.get()
            repeat(7) {
                compose.runOnIdle { request.intValue++ }
                compose.mainClock.advanceTimeBy(80)
                compose.waitForIdle()
                assertTrue("HOME animation must not move away from zero",
                    position.get() <= previousOffset)
                previousOffset = position.get()
            }
            compose.mainClock.advanceTimeBy(100)
            compose.waitForIdle()
            assertEquals("Repeated HOME must finish within the original duration", 0, position.get())
            compose.runOnIdle { request.intValue++ }
            compose.mainClock.advanceTimeBy(350)
            compose.waitForIdle()
            assertEquals("HOME at origin must remain settled", 0, position.get())

            fun scrollAway() {
                compose.onRoot().performTouchInput {
                    swipe(Offset(width * .5f, height * .8f),
                        Offset(width * .5f, height * .25f), 500)
                }
                compose.mainClock.advanceTimeBy(1800)
                compose.waitForIdle()
                assertTrue("Fixture must be scrolled again", position.get() > 100)
            }

            // Exercise the ordinary Home route, not just the settled-Start route.
            scrollAway()
            compose.runOnIdle { navigationRequest.intValue++ }
            compose.mainClock.advanceTimeBy(1500)
            compose.waitForIdle()
            assertEquals("Ordinary HOME must also reset the offset", 0, position.get())

            // A cancelled request must remain pending when the interaction gate
            // reopens, even without a second Home press.
            scrollAway()
            compose.runOnIdle { request.intValue++ }
            compose.mainClock.advanceTimeBy(64)
            compose.runOnIdle { enabled.value = false }
            compose.mainClock.advanceTimeBy(100)
            compose.waitForIdle()
            assertTrue("Interrupted animation must still be scrolled", position.get() > 0)
            compose.runOnIdle { enabled.value = true }
            compose.mainClock.advanceTimeBy(1000)
            compose.waitForIdle()
            assertEquals("Interrupted HOME must retry on readiness", 0, position.get())

            repeat(3) {
                scrollAway()
                compose.runOnIdle { request.intValue++ }
                compose.mainClock.advanceTimeBy(850)
                compose.waitForIdle()
                assertEquals("Later HOME requests must keep working", 0, position.get())
            }
        } finally {
            PhoneLayoutStore.saveOrder(context, mode, oldOrder)
        }
    }
}
