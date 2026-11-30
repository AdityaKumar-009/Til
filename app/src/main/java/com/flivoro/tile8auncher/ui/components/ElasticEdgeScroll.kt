package com.flivoro.tile8auncher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.sign

/**
 * A single elastic coordinate in gesture pixels. Resistance is applied only
 * at render time, so dragging, reversing and spring release share the same
 * continuous displacement and velocity instead of independent tweens.
 */
internal object ElasticEdgePhysics {
    const val stiffness = 180f
    const val damping = .74f

    fun display(raw: Float, cap: Float, resistance: Float): Float {
        if (!raw.isFinite() || cap <= 0f) return 0f
        return raw.sign * cap * (1f - exp(-abs(raw) * resistance / cap))
    }

    fun raw(display: Float, cap: Float, resistance: Float): Float {
        if (cap <= 0f || !display.isFinite()) return 0f
        val fraction = (abs(display) / cap).coerceIn(0f, .999999f)
        return -display.sign * cap / resistance * ln(1f - fraction)
    }

    fun releaseVelocity(velocity: Float, cap: Float, resistance: Float): Float =
        if (velocity.isFinite()) velocity.coerceIn(-cap * 18f / resistance, cap * 18f / resistance) else 0f

    fun unwind(raw: Float, delta: Float): Float =
        if (raw * delta < 0f) delta.sign * min(abs(raw), abs(delta)) else 0f
}

/** Compatibility for the resistance regression tests and existing callers. */
internal fun elasticOffset(offset: Float, delta: Float, cap: Float, resistance: Float): Float =
    ElasticEdgePhysics.display(ElasticEdgePhysics.raw(offset, cap, resistance) + delta, cap, resistance)

private class ElasticEdgeState {
    var raw by mutableFloatStateOf(0f)
    var viewport by mutableFloatStateOf(0f)
    var job: Job? = null
    var interceptedVelocity = 0f
    var pulledByTouch = false
    var searchRequested = false
    fun interrupt() {
        job?.cancel()
        job = null
    }
    fun reset() {
        interrupt()
        raw = 0f
        interceptedVelocity = 0f
        pulledByTouch = false
        searchRequested = false
    }
}

@Composable
internal fun Modifier.elasticEdgeScroll(
    horizontal: Boolean,
    resistance: Float,
    maxOverscroll: Dp,
    classicPhone: Boolean = false,
    onTopPullRelease: (() -> Unit)? = null,
    onContentConsumed: ((Float) -> Unit)? = null,
    enabled: Boolean = true,
): Modifier {
    val density = LocalDensity.current
    val maxPx = with(density) { maxOverscroll.toPx() }.coerceAtLeast(1f)
    val factor = resistance.coerceIn(.05f, 1f)
    val state = remember(horizontal) { ElasticEdgeState() }
    val scope = rememberCoroutineScope()
    val latestEnabled by rememberUpdatedState(enabled)
    val latestSearch by rememberUpdatedState(onTopPullRelease)
    val latestConsumed by rememberUpdatedState(onContentConsumed)
    val animation = remember { Animatable(0f) }
    fun cap(): Float = min(maxPx, if (state.viewport > 0f)
        state.viewport * (if (classicPhone) .36f else .24f) else maxPx).coerceAtLeast(1f)
    fun offset(): Float = ElasticEdgePhysics.display(state.raw, cap(), factor)
    fun axis(value: Offset): Float = if (horizontal) value.x else value.y
    fun axis(value: Velocity): Float = if (horizontal) value.x else value.y
    fun delta(value: Float): Offset = if (horizontal) Offset(value, 0f) else Offset(0f, value)
    fun velocity(value: Float): Velocity = if (horizontal) Velocity(value, 0f) else Velocity(0f, value)

    LaunchedEffect(enabled, horizontal, maxPx, factor) { if (!enabled) state.reset() }

    fun release(speed: Float) {
        state.interrupt()
        val start = state.raw
        val v = ElasticEdgePhysics.releaseVelocity(speed, cap(), factor)
        if (abs(start) < .05f && abs(v) < 1f) {
            state.raw = 0f
            return
        }
        state.job = scope.launch {
            animation.snapTo(start)
            animation.animateTo(0f, initialVelocity = v,
                animationSpec = spring(dampingRatio = ElasticEdgePhysics.damping,
                    stiffness = ElasticEdgePhysics.stiffness, visibilityThreshold = .1f)) {
                state.raw = value
            }
            state.raw = 0f
        }
    }

    val connection = remember(horizontal, maxPx, factor, classicPhone) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val amount = axis(available)
                if (!latestEnabled || source != NestedScrollSource.UserInput || amount == 0f)
                    return Offset.Zero
                // Grabbing an ongoing spring keeps its current position.
                state.interrupt()
                val used = ElasticEdgePhysics.unwind(state.raw, amount)
                state.raw += used
                if (abs(state.raw) < .05f) state.raw = 0f
                return delta(used)
            }

            override fun onPostScroll(consumed: Offset, available: Offset,
                                      source: NestedScrollSource): Offset {
                if (!latestEnabled) return Offset.Zero
                val moved = axis(consumed)
                if (moved != 0f) latestConsumed?.invoke(moved)
                val amount = axis(available)
                if (amount == 0f || source != NestedScrollSource.UserInput) {
                    // Let the real fling stop at the edge. Its unconsumed velocity
                    // arrives in onPostFling and becomes the spring's initial speed.
                    return Offset.Zero
                }
                state.interrupt()
                // Once visually saturated, further drag must not add a huge
                // invisible spring displacement or a long dead zone on reversal.
                val limit = cap() * 5f / factor
                state.raw = (state.raw + amount).coerceIn(-limit, limit)
                state.pulledByTouch = true
                return delta(amount)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!latestEnabled) return Velocity.Zero
                val speed = axis(available)
                state.searchRequested = classicPhone && state.pulledByTouch &&
                    offset() >= cap() * .52f && latestSearch != null
                state.pulledByTouch = false
                // While stretched, the gesture belongs to the elastic coordinate.
                // Transfer its actual release velocity instead of starting a second
                // content fling that would move the list underneath the rebound.
                state.interceptedVelocity = if (abs(state.raw) > .05f) speed else 0f
                return velocity(state.interceptedVelocity)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (!latestEnabled) return Velocity.Zero
                val residual = axis(available)
                val speed = if (state.interceptedVelocity != 0f) state.interceptedVelocity else residual
                state.interceptedVelocity = 0f
                val search = state.searchRequested
                state.searchRequested = false
                release(speed)
                if (search) latestSearch?.invoke()
                return velocity(residual)
            }
        }
    }
    return this.onSizeChanged {
        state.viewport = (if (horizontal) it.width else it.height).toFloat()
    }.nestedScroll(connection).graphicsLayer {
        val displacement = if (latestEnabled) offset() else 0f
        val stretch = (abs(displacement) / cap()).coerceIn(0f, 1f)
        // Translate and gently deform together. The edge being pulled is the
        // pivot; the content relaxes with the same spring, not a second timer.
        val compression = if (classicPhone) 1f - 58f / 62f else .045f
        if (horizontal) {
            translationX = displacement
            scaleX = 1f - stretch * compression
            transformOrigin = TransformOrigin(if (displacement >= 0f) 0f else 1f, .5f)
        } else {
            translationY = displacement
            scaleY = 1f - stretch * compression
            transformOrigin = TransformOrigin(.5f, if (displacement >= 0f) 0f else 1f)
        }
    }
}
