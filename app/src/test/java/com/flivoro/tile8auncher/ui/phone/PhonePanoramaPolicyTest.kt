package com.flivoro.tile8auncher.ui.phone

import org.junit.Assert.*
import org.junit.Test

class PhonePanoramaPolicyTest {
    @Test fun slowDeliberateSwipesCommitInBothDirections() {
        assertTrue(PhonePanoramaPolicy.destination(false, .35f, 0f))
        assertFalse(PhonePanoramaPolicy.destination(true, .65f, 0f))
        assertFalse(PhonePanoramaPolicy.destination(false, .15f, 0f))
        assertTrue(PhonePanoramaPolicy.destination(true, .85f, 0f))
    }

    @Test fun shortFastFlingAndFinalVelocityNoise() {
        assertTrue(PhonePanoramaPolicy.destination(false, .10f, -950f))
        assertFalse(PhonePanoramaPolicy.destination(true, .90f, 950f))
        assertTrue(PhonePanoramaPolicy.destination(false, .55f, 900f))
        assertFalse(PhonePanoramaPolicy.destination(true, .45f, -900f))
        assertFalse(PhonePanoramaPolicy.destination(false, .01f, -2000f))
        assertTrue(PhonePanoramaPolicy.destination(true, .99f, 2000f))
    }

    @Test fun trackingIsViewportRelativeAndBounded() {
        for (width in listOf(360f, 1080f, 2400f)) {
            var position = 0f
            repeat(40) { position = PhonePanoramaPolicy.advance(position, -width / 100f, width) }
            assertEquals(.40f, position, .0001f)
            assertTrue(PhonePanoramaPolicy.destination(false, position, 0f))
            position = PhonePanoramaPolicy.advance(position, -width, width)
            assertEquals(1f, position, 0f)
            repeat(40) { position = PhonePanoramaPolicy.advance(position, width / 100f, width) }
            assertEquals(.60f, position, .0001f)
            assertFalse(PhonePanoramaPolicy.destination(true, position, 0f))
        }
    }
}
