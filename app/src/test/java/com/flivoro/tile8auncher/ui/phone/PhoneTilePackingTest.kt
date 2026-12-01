package com.flivoro.tile8auncher.ui.phone

import com.flivoro.tile8auncher.data.TileSize
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneTilePackingTest {
    @Test fun classicFourColumnPackingHasNoOverlaps() = verifyPacking(4)

    @Test fun denseSixColumnPackingHasNoOverlaps() = verifyPacking(6)

    private fun verifyPacking(columns: Int) {
        val tiles = listOf(
            TileSize.MEDIUM, TileSize.SMALL, TileSize.SMALL, TileSize.WIDE,
            TileSize.LARGE, TileSize.SMALL, TileSize.MEDIUM, TileSize.SMALL,
            TileSize.WIDE, TileSize.MEDIUM, TileSize.SMALL, TileSize.SMALL,
        )
        val slots = packPhoneTiles(tiles, columns)
        assertEquals(tiles.size, slots.size)
        val occupied = mutableSetOf<Pair<Int, Int>>()
        slots.forEach { tile ->
            assertTrue(tile.column >= 0)
            assertTrue(tile.column + tile.columns <= columns)
            assertTrue(tile.row >= 0)
            for (y in tile.row until tile.row + tile.rows) {
                for (x in tile.column until tile.column + tile.columns) {
                    assertTrue("Tiles must not overlap", occupied.add(x to y))
                }
            }
        }
    }

    @Test fun discoDragPreviewMovesForwardAndBackwardWithoutOverlap() {
        val sizes = List(8) { TileSize.MEDIUM }
        val initial = packPhoneTiles(sizes, 4)
        val forward = ClassicPhoneEditMotion.previewSlots(sizes, 4, 0, 3)
        assertEquals(initial[3], forward[0])
        assertEquals(initial[0], forward[1])
        val backward = ClassicPhoneEditMotion.previewSlots(sizes, 4, 3, 0)
        assertEquals(initial[0], backward[3])
        assertEquals(initial[1], backward[0])
        assertEquals(initial.toSet(), forward.toSet())
        assertEquals(initial.toSet(), backward.toSet())
    }

    @Test fun discoDragTargetUsesFingerTravelAndIncludesOriginalSlot() {
        val slots = packPhoneTiles(List(8) { TileSize.MEDIUM }, 4)
        assertEquals(0, ClassicPhoneEditMotion.dragTarget(slots, 0, Offset(10f, 10f), 100f))
        assertEquals(1, ClassicPhoneEditMotion.dragTarget(slots, 0, Offset(200f, 0f), 100f))
        assertEquals(2, ClassicPhoneEditMotion.dragTarget(slots, 0, Offset(0f, 200f), 100f))
        assertTrue(ClassicPhoneEditMotion.isCentered(slots, 0, 1, Offset(200f, 0f), 100f))
        assertTrue(!ClassicPhoneEditMotion.isCentered(slots, 0, 1, Offset(110f, 0f), 100f))
    }

    @Test fun emptyStartProducesNoSlots() {
        assertTrue(packPhoneTiles(emptyList(), 4).isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun unsupportedColumnCountIsRejected() {
        packPhoneTiles(listOf(TileSize.SMALL), 5)
    }
}
