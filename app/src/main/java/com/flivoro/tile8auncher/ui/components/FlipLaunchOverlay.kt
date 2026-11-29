package com.flivoro.tile8auncher.ui.components

import android.graphics.Matrix
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.flivoro.tile8auncher.data.FlipAnimationMode
import com.flivoro.tile8auncher.features.MasterLaunchAnimation
import com.flivoro.tile8auncher.data.TimeCurve
import com.flivoro.tile8auncher.data.TileType
import com.flivoro.tile8auncher.ui.animation.FlipAnimationDirection
import com.flivoro.tile8auncher.ui.animation.FlipAnimationState
import com.flivoro.tile8auncher.ui.animation.FlipReverseReason
import com.flivoro.tile8auncher.ui.animation.LaunchFrame
import com.flivoro.tile8auncher.ui.animation.Quad
import com.flivoro.tile8auncher.ui.animation.WindowsLaunchMotion
import com.flivoro.tile8auncher.ui.animation.AllAppsLaunchMotion
import com.flivoro.tile8auncher.ui.animation.LaunchOrigin
import com.flivoro.tile8auncher.ui.phone.sourceColorArrival
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.min
import kotlin.math.cbrt
import kotlin.math.roundToInt

/** A single rotating plane, viewed from the center of the launcher window. */
@Composable
fun FlipLaunchOverlay(
    state: FlipAnimationState,
    progress: Animatable<Float, AnimationVector1D>,
    onAnimationEnd: () -> Unit,
    onReverseAnimationEnd: (FlipReverseReason) -> Unit,
    destinationContent: (@Composable () -> Unit)? = null,
    /** Optional real source renderer for phone skins borrowing Desktop motion. */
    sourceFace: (@Composable (Modifier) -> Unit)? = null,
    destinationIcon: (@Composable (Modifier) -> Unit)? = null,
    sourceForeground: (@Composable (Modifier) -> Unit)? = null,
    sourceBackground: (@Composable (Modifier) -> Unit)? = null,
) {
    val tile = state.sourceTile ?: return
    if (!state.isRunning) return
    if (state.masterLaunchAnimation.isStory) {
        StoryLaunchOverlay(
            state, progress, onAnimationEnd, onReverseAnimationEnd,
            destinationContent = destinationContent,
            sourceFace = sourceFace,
            destinationIcon = destinationIcon,
            sourceForeground = sourceForeground,
            sourceBackground = sourceBackground,
        )
        return
    }
    if (state.masterLaunchAnimation == MasterLaunchAnimation.PHONE_8 ||
        state.masterLaunchAnimation == MasterLaunchAnimation.MOBILE_10) {
        SharedLaunchOverlay(
            state = state,
            progress = progress,
            onAnimationEnd = onAnimationEnd,
            onReverseAnimationEnd = onReverseAnimationEnd,
            destinationContent = destinationContent,
        )
        return
    }
    val modern = state.animationMode == FlipAnimationMode.MODERN
    val allApps = state.origin == LaunchOrigin.ALL_APPS
    val finishForward by rememberUpdatedState(onAnimationEnd)
    val finishReverse by rememberUpdatedState(onReverseAnimationEnd)
    val latestReverseReason by rememberUpdatedState(state.reverseReason)
    var finalFrameDrawn by remember(tile.id, state.sourceBounds) { mutableStateOf(false) }
    var sourceFrameDrawn by remember(tile.id, state.sourceBounds) { mutableStateOf(false) }

    LaunchedEffect(tile.id, state.sourceBounds, state.direction) {
        val fullDuration = state.timing.durationMillis.coerceIn(100, 2000)
        when (state.direction) {
            FlipAnimationDirection.FORWARD -> {
                finalFrameDrawn = false
                sourceFrameDrawn = false
                progress.snapTo(0f)
                progress.animateTo(
                    1f,
                    tween(durationMillis = fullDuration, easing = LinearEasing),
                )
                // A completed Animatable value is not proof that its final frame was drawn.
                // Let that frame be submitted before another Activity can cover this window.
                snapshotFlow { finalFrameDrawn }.first { it }
                withFrameNanos { }
                finishForward()
            }

            FlipAnimationDirection.REVERSE -> {
                sourceFrameDrawn = false
                val currentProgress = progress.value
                    .takeIf(Float::isFinite)
                    ?.coerceIn(0f, 1f)
                    ?: 0f
                val reverseDuration = (fullDuration * currentProgress).roundToInt()
                if (reverseDuration <= 0) {
                    progress.snapTo(0f)
                } else {
                    // The raw launch timeline is linear. Running only the elapsed portion
                    // backward retraces the exact fitted geometry, easing and face change.
                    progress.animateTo(
                        0f,
                        tween(durationMillis = reverseDuration, easing = LinearEasing),
                    )
                }
                // Phone modes borrowing Desktop can temporarily unmount or cull
                // the source face while Android returns. A face-specific draw
                // acknowledgment must never hold the launcher hostage. Prefer
                // the painted frame, but always release the reverse on completion.
                withTimeoutOrNull(240L) {
                    snapshotFlow { sourceFrameDrawn }.first { it }
                }
                withFrameNanos { }
                finishReverse(latestReverseReason ?: FlipReverseReason.BACK)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().clipToBounds()
            .drawWithContent {
                drawContent()
                // The overlay itself is guaranteed to be on the returning
                // window; its front face may be culled on phone displays.
                if (progress.value <= .0001f && !sourceFrameDrawn) sourceFrameDrawn = true
            }
            .pointerInput(Unit) {
                // The launch owns input until its handoff, including taps outside the card.
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                    }
                }
            },
    ) {
        val density = LocalDensity.current
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        var windowOrigin by remember { mutableStateOf(Offset.Zero) }
        val source = WindowsLaunchMotion.sourceBounds(
            state.sourceBounds.translate(-windowOrigin), width, height)
        val frontMatrix = remember { Matrix() }
        val backMatrix = remember { Matrix() }
        val logoMatrix = remember { Matrix() }
        val frontPoints = remember { FloatArray(8) }
        val backPoints = remember { FloatArray(8) }
        val logoPoints = remember { FloatArray(8) }
        var sourceLogo by remember(state.sourceTile?.id, state.sourceBounds) { mutableStateOf<Rect?>(null) }
        val sharedLogo = sourceFace == null && !allApps &&
            destinationContent == null && tile.tileType !in listOf(
            TileType.CLOCK, TileType.CALENDAR, TileType.DESKTOP)
        val frontRect = remember(source.width, source.height) {
            floatArrayOf(0f, 0f, source.width, 0f, source.width, source.height, 0f, source.height)
        }
        val backRect = remember(width, height) {
            floatArrayOf(0f, 0f, width, 0f, width, height, 0f, height)
        }
        // Front, back and logo previously reconstructed the entire spatial
        // projection independently every time they drew. On phone modes borrowing
        // Desktop motion this tripled the motion-curve inversions and perspective
        // calculations on the UI thread. One snapshot-derived frame is shared.
        val currentFrame by remember(source, width, height, modern, allApps, state.timing) {
            derivedStateOf {
                val time = progress.value
                if (allApps) {
                    AllAppsLaunchMotion.frame(
                        if (state.timing.curve == TimeCurve.REFERENCE) time
                        else AllAppsLaunchMotion.progressForExpansion(state.timing.transform(time)),
                        width, height,
                    )
                } else {
                    val motionProgress = when {
                        state.timing.curve == TimeCurve.REFERENCE -> time
                        modern -> 1f - cbrt(1f - state.timing.transform(time))
                        else -> WindowsLaunchMotion.progressForRotation(state.timing.transform(time))
                    }
                    WindowsLaunchMotion.frame(motionProgress, source, width, height, modern)
                }
            }
        }
        fun frame(): LaunchFrame = currentFrame
        fun photoWindowProjection(points: FloatArray): Matrix? {
            val projected = FloatArray(8)
            frame().quad.writeTo(projected)
            val matrix = Matrix()
            if (!matrix.setPolyToPoly(points, 0, projected, 0, 4)) return null
            matrix.postTranslate(windowOrigin.x, windowOrigin.y)
            return matrix
        }

        Box(Modifier.fillMaxSize().onGloballyPositioned { windowOrigin = it.positionInWindow() }) {
            // Both faces have fixed layout dimensions. Progress is read only during
            // drawing, so animation does not remeasure text or icons every frame.
            // One physical source actor, rendered using the visual rules of
            // the INTERFACE mode, never a desktop-derived duplicate app icon.
            val physicalSource = Modifier.requiredSize(
                with(density) { source.width.toDp() },
                with(density) { source.height.toDp() },
            ).projectedFace(
                frontMatrix, frontRect, frontPoints,
                frame = ::frame, visible = { it.isFrontFace && !modern && !allApps },
                onDrawn = { if (progress.value <= 0f) sourceFrameDrawn = true },
            )
            CompositionLocalProvider(LocalTileWallpaperWindowProjection provides
                { _, _ -> photoWindowProjection(frontRect) }) {
            if (sourceFace != null) {
                sourceFace(physicalSource)
            } else {
                WindowsTileFace(tile, state.appIcon,
                    physicalSource,
                    backgroundAlpha = if (state.sourcePictureMode)
                        sourceColorArrival(progress.value) else 1f,
                    backgroundContent = if (state.sourcePictureMode) {
                        {
                            PhoneTilePicture(
                                modifier = Modifier.fillMaxSize().graphicsLayer {
                                    alpha = 1f - sourceColorArrival(progress.value)
                                },
                                wallpaperStyle = state.sourceWallpaperStyle,
                                tileLeftPx = state.sourceBounds.left - windowOrigin.x,
                                tileTopPx = state.sourceBounds.top - windowOrigin.y,
                                gridWidthPx = width,
                                gridHeightPx = height,
                            )
                        }
                    } else null,
                    logoModifier = if (sharedLogo) Modifier
                        .onGloballyPositioned {
                            sourceLogo = it.boundsInWindow().translate(-windowOrigin)
                        }
                        .alpha(0f) else Modifier,
                )
            }
            }
            val iconSize = with(density) { (min(width, height) * .20f).toDp() }
                .coerceIn(48.dp, 104.dp)
            Box(
                modifier = Modifier.fillMaxSize()
                    .graphicsLayer { alpha = if (allApps) AllAppsLaunchMotion.opacity(progress.value) else 1f }
                    .projectedFace(backMatrix, backRect, backPoints,
                        frame = ::frame, visible = { !it.isFrontFace || modern },
                        onDrawn = {
                            if (progress.value >= 1f) finalFrameDrawn = true
                            if (progress.value <= 0f) sourceFrameDrawn = true
                        })
                    .background(state.accentColor),
                contentAlignment = Alignment.Center,
            ) {
                if (modern && state.sourcePictureMode && !allApps) {
                    CompositionLocalProvider(LocalTileWallpaperWindowProjection provides
                        { _, _ -> photoWindowProjection(backRect) }) {
                        PhoneTilePicture(
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                alpha = 1f - sourceColorArrival(progress.value)
                            },
                            wallpaperStyle = state.sourceWallpaperStyle,
                            tileLeftPx = 0f, tileTopPx = 0f, gridWidthPx = width, gridHeightPx = height,
                        )
                    }
                }
                if (destinationContent != null) {
                    destinationContent()
                } else if (destinationIcon != null) {
                    destinationIcon(Modifier.size(iconSize))
                } else if (!sharedLogo) when {
                    tile.iconGlyph.isNotEmpty() && tile.iconGlyph != "app" -> MetroIcon(tile.iconGlyph, color = Color.White, size = iconSize)
                    state.appIcon != null -> Image(state.appIcon, tile.title, Modifier.size(iconSize))
                    else -> MetroIcon("app", color = Color.White, size = iconSize)
                }
            }
            if (sharedLogo) {
                // This is the same drawable for the entire turn. Replacing two
                // independently scaled face icons at the edge caused a size reset.
                val logoSizePx = with(density) { iconSize.toPx() }
                val logoRect = remember(logoSizePx) {
                    floatArrayOf(0f, 0f, logoSizePx, 0f, logoSizePx, logoSizePx, 0f, logoSizePx)
                }
                Box(Modifier.size(iconSize)
                    .projectedFace(logoMatrix, logoRect, logoPoints,
                        frame = ::frame, visible = { sourceLogo != null },
                        quad = { current -> WindowsLaunchMotion.logoQuad(current, source,
                            width, height, sourceLogo ?: Rect.Zero, logoSizePx) })) {
                    when {
                        tile.iconGlyph.isNotEmpty() && tile.iconGlyph != "app" -> MetroIcon(tile.iconGlyph, color = Color.White, size = iconSize)
                        state.appIcon != null -> Image(state.appIcon, tile.title, Modifier.fillMaxSize())
                        else -> MetroIcon("app", color = Color.White, size = iconSize)
                    }
                }
            }
        }
    }
}

private fun Modifier.projectedFace(
    matrix: Matrix,
    sourcePoints: FloatArray,
    destinationPoints: FloatArray,
    frame: () -> LaunchFrame,
    visible: (LaunchFrame) -> Boolean,
    quad: (LaunchFrame) -> Quad = { it.quad },
    onDrawn: () -> Unit = {},
): Modifier = drawWithContent {
    val current = frame()
    if (visible(current) && current.quad.bounds.width > .1f) {
        quad(current).writeTo(destinationPoints)
        matrix.reset()
        if (matrix.setPolyToPoly(sourcePoints, 0, destinationPoints, 0, 4)) {
            val canvas = drawContext.canvas.nativeCanvas
            val checkpoint = canvas.save()
            canvas.concat(matrix)
            drawContent()
            canvas.restoreToCount(checkpoint)
            onDrawn()
        }
    }
}
