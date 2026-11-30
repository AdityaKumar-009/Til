package com.flivoro.tile8auncher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.ui.platform.LocalContext
import com.flivoro.tile8auncher.features.LauncherFeatureRuntime
import com.flivoro.tile8auncher.features.LauncherFeatureStore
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

    fun atEdge(direction: Float, canScrollBackward: Boolean, canScrollForward: Boolean): Boolean =
        direction.isFinite() && direction != 0f &&
            (if (direction > 0f) !canScrollBackward else !canScrollForward)

    fun impactVelocity(residual: Float, impactDirection: Float, intercepted: Float,
                       canScrollBackward: Boolean, canScrollForward: Boolean): Float = when {
        intercepted != 0f && atEdge(intercepted, canScrollBackward, canScrollForward) -> intercepted
        residual * impactDirection > 0f && atEdge(residual, canScrollBackward, canScrollForward) -> residual
        else -> 0f
    }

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
    var edgeDirection by mutableFloatStateOf(0f)
    var flingImpactDirection = 0f
    var interceptedVelocity = 0f
    var pulledByTouch = false
    var searchRequested = false
    var searchPullRaw = 0f
    fun interrupt() {
        job?.cancel()
        job = null
    }
    fun reset() {
        interrupt()
        raw = 0f
        interceptedVelocity = 0f
        edgeDirection = 0f
        flingImpactDirection = 0f
        pulledByTouch = false
        searchRequested = false
        searchPullRaw = 0f
    }
}

@Composable
internal fun Modifier.elasticEdgeScroll(
    scrollState: ScrollableState,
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
    val context = LocalContext.current
    val revision = LauncherFeatureRuntime.overscrollRevision
    val preference = remember(context, revision) { LauncherFeatureStore.elasticOverscrollEnabled(context) }
    val latestInteractionEnabled by rememberUpdatedState(enabled)
    val latestEnabled by rememberUpdatedState(enabled && preference)
    val latestScrollState by rememberUpdatedState(scrollState)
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

    fun atEdge(direction: Float): Boolean = ElasticEdgePhysics.atEdge(direction,
        latestScrollState.canScrollBackward, latestScrollState.canScrollForward)

    LaunchedEffect(enabled, preference, horizontal, maxPx, factor) {
        if (!enabled || !preference) state.reset()
    }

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
                if (!latestInteractionEnabled || source != NestedScrollSource.UserInput || amount == 0f)
                    return Offset.Zero
                if (amount < 0f || !atEdge(amount)) state.searchPullRaw = 0f
                if (!latestEnabled) return Offset.Zero
                // Moving into the list immediately belongs to normal scrolling.
                // An old rebound must not absorb a swipe toward the other end.
                if (!atEdge(amount) || (state.edgeDirection != 0f &&
                        amount * state.edgeDirection < 0f)) {
                    state.reset()
                    return Offset.Zero
                }
                state.interrupt()
                state.flingImpactDirection = 0f
                if (state.raw * amount < 0f) state.raw = 0f
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset,
                                      source: NestedScrollSource): Offset {
                val moved = axis(consumed)
                // Wallpaper parallax must still work with the bounce disabled.
                if (moved != 0f) latestConsumed?.invoke(moved)
                if (!latestInteractionEnabled) return Offset.Zero
                // Pull-to-search is an existing Lumia navigation gesture,
                // not the optional visual bounce. Keep it available when off.
                val amount = axis(available)
                if (classicPhone && latestSearch != null && source == NestedScrollSource.UserInput &&
                    amount > 0f && atEdge(amount)) {
                    state.searchPullRaw = (state.searchPullRaw + amount).coerceAtMost(cap() * 5f / factor)
                }
                if (!latestEnabled) return Offset.Zero
                if (moved != 0f && state.edgeDirection != 0f &&
                    !atEdge(state.edgeDirection)) state.reset()
                if (!amount.isFinite() || abs(amount) < .5f || !atEdge(amount)) return Offset.Zero
                if (source != NestedScrollSource.UserInput) {
                    // Only actual leftover travel at a real edge arms the
                    // impact. A canceled interior fling cannot start a spring.
                    state.flingImpactDirection = amount.sign
                    return Offset.Zero
                }
                state.interrupt()
                state.edgeDirection = amount.sign
                // Once visually saturated, further drag must not add a huge
                // invisible spring displacement or a long dead zone on reversal.
                val limit = cap() * 5f / factor
                state.raw = (state.raw + amount).coerceIn(-limit, limit)
                state.pulledByTouch = true
                return delta(amount)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!latestInteractionEnabled) return Velocity.Zero
                val speed = axis(available)
                state.searchRequested = classicPhone && atEdge(1f) && latestSearch != null &&
                    ElasticEdgePhysics.display(state.searchPullRaw, cap(), factor) >= cap() * .52f
                state.searchPullRaw = 0f
                state.pulledByTouch = false
                if (!latestEnabled) return Velocity.Zero
                // While stretched, the gesture belongs to the elastic coordinate.
                // Transfer its actual release velocity instead of starting a second
                // content fling that would move the list underneath the rebound.
                state.flingImpactDirection = if (atEdge(speed)) speed.sign else 0f
                state.interceptedVelocity = if (abs(state.raw) > .05f &&
                    state.edgeDirection * speed > 0f && atEdge(speed)) speed else 0f
                if (state.interceptedVelocity == 0f && speed != 0f && !atEdge(speed)) state.reset()
                return velocity(state.interceptedVelocity)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (!latestInteractionEnabled) return Velocity.Zero
                if (!latestEnabled) {
                    val search = state.searchRequested
                    state.reset()
                    if (search && atEdge(1f)) latestSearch?.invoke()
                    return Velocity.Zero
                }
                val residual = axis(available)
                val intercepted = state.interceptedVelocity
                val impact = state.flingImpactDirection
                val search = state.searchRequested
                state.interceptedVelocity = 0f
                state.flingImpactDirection = 0f
                state.searchRequested = false
                val speed = ElasticEdgePhysics.impactVelocity(residual, impact, intercepted,
                    latestScrollState.canScrollBackward, latestScrollState.canScrollForward)
                val pulled = state.edgeDirection != 0f && atEdge(state.edgeDirection)
                if (speed != 0f || pulled && abs(state.raw) > .05f) {
                    if (speed != 0f) state.edgeDirection = speed.sign
                    release(speed)
                } else state.reset()
                if (search && atEdge(1f)) latestSearch?.invoke()
                return if (speed != 0f && intercepted == 0f) velocity(residual) else Velocity.Zero
            }
        }
    }
    return this.onSizeChanged {
        state.viewport = (if (horizontal) it.width else it.height).toFloat()
    }.nestedScroll(connection).graphicsLayer {
        val displacement = if (latestEnabled && atEdge(state.edgeDirection)) offset() else 0f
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
