package com.flivoro.tile8auncher

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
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
import com.flivoro.tile8auncher.ui.phone.PhoneFolderStore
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

    @Test fun classicDragScrollsAtEdgesAndCreatesFolderOnStationaryHover() =
        checkDragAndFolder(LauncherUiMode.PHONE_8)

    @Test fun mobileDragScrollsAtEdgesAndCreatesFolderOnStationaryHover() =
        checkDragAndFolder(LauncherUiMode.MOBILE_10)

    private fun checkDragAndFolder(mode: LauncherUiMode) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val tiles = List(40) { i ->
            TileModel(id = "drag_fixture_$i", title = "Drag $i", colorValue = 0xff0078d7,
                iconGlyph = "A", size = TileSize.MEDIUM)
        }
        val oldOrder = PhoneLayoutStore.order(context, mode, emptyList())
        val oldFolders = PhoneFolderStore.read(context, mode)
        val oldColumns = LauncherFeatureStore.phoneSmallColumns(context, mode)
        PhoneLayoutStore.saveOrder(context, mode, tiles.map { it.id })
        PhoneFolderStore.save(context, mode, emptyList())
        LauncherFeatureStore.setPhoneSmallColumns(context, mode, 4)
        val offset = AtomicInteger(0)
        val navigationRequest = mutableIntStateOf(0)
        val repository = AppsRepository(context)
        try {
            compose.setContent {
                MaterialTheme {
                    PhoneLauncherSurface(mode = mode, tiles = tiles, sections = emptyList(),
                        appsRepository = repository, homeRequest = navigationRequest.intValue, entranceRequest = 0,
                        launchingTileId = null, isLaunching = false, interactionEnabled = true,
                        wallpaperStyle = 0, onWallpaperScrollOffsetChanged = { offset.set(it.toInt()) },
                        onLaunch = { _, _, _ -> }, onExitFinished = {},
                        onOpenSettings = {}, onOpenAppInfo = {})
                }
            }
            fun tileCenter(index: Int): Offset = compose.onNodeWithTag(
                "phone-start-tile-drag_fixture_$index", useUnmergedTree = true
            ).fetchSemanticsNode().boundsInRoot.center
            val root = compose.onRoot()
            fun hoverFirstOverSecond() {
                val first = tileCenter(0)
                val second = tileCenter(1)
                root.performTouchInput { down(first) }
                // Real elapsed time is required: the hover clock runs without move events.
                Thread.sleep(1100)
                root.performTouchInput { moveTo(second) }
                compose.waitUntil(timeoutMillis = 4000) {
                    compose.onAllNodesWithTag("phone-folder-drop-ready", useUnmergedTree = true)
                        .fetchSemanticsNodes().isNotEmpty()
                }
            }

            hoverFirstOverSecond()
            // Exit edit mode while a valid drop is armed. Releasing the old
            // finger must not create the folder or persist a stale reorder.
            compose.runOnIdle { navigationRequest.intValue++ }
            compose.waitUntil(timeoutMillis = 4000) {
                compose.onAllNodesWithTag("phone-folder-drop-ready", useUnmergedTree = true)
                    .fetchSemanticsNodes().isEmpty() &&
                    compose.onAllNodesWithTag("phone-tile-drag-handle", useUnmergedTree = true)
                        .fetchSemanticsNodes().isEmpty()
            }
            root.performTouchInput { up() }
            compose.waitForIdle()
            assertTrue("Closed edit session cannot create a folder",
                PhoneFolderStore.read(context, mode).isEmpty())
            assertEquals("Closed edit session cannot persist a reorder",
                tiles.map { it.id }, PhoneLayoutStore.order(context, mode, emptyList()))

            // A fresh long press must still be able to create the same folder.
            hoverFirstOverSecond()
            root.performTouchInput { up() }
            compose.waitUntil(timeoutMillis = 4000) {
                PhoneFolderStore.read(context, mode).any {
                    it.children.toSet() == setOf("drag_fixture_0", "drag_fixture_1")
                }
            }
            compose.waitForIdle()
            val source = tileCenter(2)
            root.performTouchInput { down(source) }
            Thread.sleep(1100)
            root.performTouchInput { moveTo(Offset(source.x, height * .94f)) }
            compose.waitUntil(timeoutMillis = 5000) { offset.get() > 100 }
            val downOffset = offset.get()
            root.performTouchInput { moveTo(Offset(source.x, height * .04f)) }
            compose.waitUntil(timeoutMillis = 5000) { offset.get() < downOffset }
            root.performTouchInput { up() }
            compose.waitForIdle()
            val settled = offset.get()
            Thread.sleep(300)
            assertEquals("Auto-scroll must stop on release", settled, offset.get())
        } finally {
            PhoneLayoutStore.saveOrder(context, mode, oldOrder)
            PhoneFolderStore.save(context, mode, oldFolders)
            LauncherFeatureStore.setPhoneSmallColumns(context, mode, oldColumns)
        }
    }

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
