package com.flivoro.tile8auncher.ui.components

import androidx.compose.animation.core.FloatSpringSpec
import org.junit.Assert.*
import org.junit.Test

class ElasticScrollTest {
    @Test fun rawGestureUnwindsContinuouslyBeforeListReceivesRemainingDelta() {
        val cap = 100f
        val resistance = .52f
        val pull = 240f
        val stretched = ElasticEdgePhysics.display(pull, cap, resistance)
        assertEquals(pull, ElasticEdgePhysics.raw(stretched, cap, resistance), .001f)
        val partial = ElasticEdgePhysics.unwind(pull, -120f)
        assertEquals(-120f, partial, 0f)
        val reduced = ElasticEdgePhysics.display(pull + partial, cap, resistance)
        assertTrue(reduced in 0f..stretched)
        assertEquals(-120f, ElasticEdgePhysics.unwind(pull + partial, -300f), 0f)
        assertEquals(120f, ElasticEdgePhysics.unwind(-120f, 300f), 0f)
        assertEquals(0f, ElasticEdgePhysics.unwind(pull, 40f), 0f)
    }

    @Test fun springUsesImpactVelocityAndDampsBackToZero() {
        val cap = 100f
        val resistance = .52f
        val spec = FloatSpringSpec(dampingRatio = ElasticEdgePhysics.damping,
            stiffness = ElasticEdgePhysics.stiffness, visibilityThreshold = .1f)
        fun track(velocity: Float) = (0..1500 step 5).map { ms ->
            val raw = spec.getValueFromNanos(ms * 1_000_000L, 0f, 0f,
                ElasticEdgePhysics.releaseVelocity(velocity, cap, resistance))
            ElasticEdgePhysics.display(raw, cap, resistance)
        }
        val slow = track(500f)
        val fast = track(2500f)
        val opposite = track(-2500f)
        assertTrue("a harder impact must stretch farther", fast.max() > slow.max() * 1.5f)
        assertTrue("spring should have a small damped recoil", fast.min() < -.05f)
        assertTrue(fast.all { kotlin.math.abs(it) <= cap })
        fast.zip(opposite).forEach { (positive, negative) -> assertEquals(positive, -negative, .001f) }
        assertEquals(0f, fast.last(), .1f)
        assertEquals(0f, slow.last(), .1f)
        assertEquals(2500f, ElasticEdgePhysics.releaseVelocity(2500f, cap, resistance), 0f)
    }

    @Test fun onlyRealOutwardEdgeImpactsCanBounce() {
        // Positive gesture motion is toward the start; negative is toward the end.
        for (speed in listOf(-4000f, -150f, 150f, 4000f)) {
            assertFalse(ElasticEdgePhysics.atEdge(speed, true, true))
            assertEquals(0f, ElasticEdgePhysics.impactVelocity(speed, speed, speed, true, true), 0f)
        }
        assertTrue(ElasticEdgePhysics.atEdge(500f, false, true))
        assertFalse(ElasticEdgePhysics.atEdge(-500f, false, true))
        assertTrue(ElasticEdgePhysics.atEdge(-500f, true, false))
        assertFalse(ElasticEdgePhysics.atEdge(500f, true, false))
        assertEquals(0f, ElasticEdgePhysics.impactVelocity(500f, 0f, 0f, false, true), 0f)
        assertEquals(0f, ElasticEdgePhysics.impactVelocity(-500f, -1f, 0f, false, true), 0f)
        assertEquals(500f, ElasticEdgePhysics.impactVelocity(500f, 1f, 0f, false, true), 0f)
        assertEquals(-500f, ElasticEdgePhysics.impactVelocity(-500f, -1f, 0f, true, false), 0f)
        // A canceled spring at the previous edge cannot affect the opposite one.
        assertEquals(0f, ElasticEdgePhysics.impactVelocity(-500f, 1f, 500f, true, false), 0f)
        assertEquals(500f, ElasticEdgePhysics.impactVelocity(0f, 1f, 500f, false, true), 0f)
    }

    @Test fun resistanceIsSymmetricBoundedAndEventRateIndependent() {
        val single = elasticOffset(0f, 500f, 100f, .52f)
        var split = 0f
        repeat(100) { split = elasticOffset(split, 5f, 100f, .52f) }
        assertEquals(single, split, .001f)
        assertEquals(-single, elasticOffset(0f, -500f, 100f, .52f), .001f)
        assertTrue(single in 0f..100f)
        assertTrue(elasticOffset(single, 100f, 100f, .52f) > single)
        assertEquals(100f, elasticOffset(0f, 100000f, 100f, .52f), .001f)
    }
}
