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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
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

/** Optional capture modifier for the actual source icon in a borrowed phone face.
 * Its own scale/tint/glyph are retained; Story and native phone paths do not use it. */
internal val LocalDesktopFlipLogoCapture = staticCompositionLocalOf<Modifier> { Modifier }

private fun sourceLogoBounds(coordinates: LayoutCoordinates, origin: Offset): Rect {
    val w = coordinates.size.width.toFloat()
    val h = coordinates.size.height.toFloat()
    val corners = listOf(Offset.Zero, Offset(w, 0f), Offset(w, h), Offset(0f, h))
        .map { coordinates.localToWindow(it) - origin }
    return Rect(corners.minOf { it.x }, corners.minOf { it.y },
        corners.maxOf { it.x }, corners.maxOf { it.y })
}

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
                withTimeoutOrNull(300L) {
                    snapshotFlow { finalFrameDrawn }.first { it }
                    withFrameNanos { }
                }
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
                withTimeoutOrNull(300L) {
                    snapshotFlow { sourceFrameDrawn }.first { it }
                    withFrameNanos { }
                }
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
        val logoRect = remember { FloatArray(8) }
        var sourceLogo by remember(state.sourceTile?.id, state.sourceBounds) { mutableStateOf<Rect?>(null) }
        // Any source template that supplies a logo can share its artwork.
        // Live-content templates without a logo slot retain the normal
        // destination renderer as a fallback.
        val sharedLogo = !modern && !allApps && destinationContent == null
        val capturedLogo = rememberGraphicsLayer()
        var logoRecorded by remember(tile.id, state.sourceBounds) { mutableStateOf(false) }
        val captureModifier = if (sharedLogo) Modifier
            .onGloballyPositioned { coordinates ->
                // Freeze measured geometry with its recorded artwork. Layout
                // callbacks from a later frame must not move the same icon.
                if (!logoRecorded) {
                    val measured = sourceLogoBounds(coordinates, windowOrigin)
                    if (measured.width > 0f && measured.height > 0f) sourceLogo = measured
                }
            }
            .drawWithContent {
                if (sourceLogo == null) {
                    drawContent()
                } else {
                    // Record the actual glyph or bitmap, without the tile's outer
                    // projective canvas. Both faces reuse this one display list.
                    if (!logoRecorded) {
                        capturedLogo.record { this@drawWithContent.drawContent() }
                        logoRecorded = true
                    }
                }
            } else Modifier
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
            CompositionLocalProvider(
                LocalTileWallpaperWindowProjection provides { _, _ -> photoWindowProjection(frontRect) },
                LocalDesktopFlipLogoCapture provides captureModifier,
            ) {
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
                    logoModifier = captureModifier,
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
                } else {
                    // Draw-phase ownership prevents one frame with both the
                    // fallback icon and the captured source logo visible.
                    Box(Modifier.size(iconSize).graphicsLayer {
                        alpha = if (sharedLogo && logoRecorded) 0f else 1f
                    }, contentAlignment = Alignment.Center) {
                        if (destinationIcon != null) {
                            destinationIcon(Modifier.fillMaxSize())
                        } else when {
                            tile.iconGlyph.isNotEmpty() && tile.iconGlyph != "app" -> MetroIcon(tile.iconGlyph, color = Color.White, size = iconSize)
                            state.appIcon != null -> Image(state.appIcon, tile.title, Modifier.fillMaxSize())
                            else -> MetroIcon("app", color = Color.White, size = iconSize)
                        }
                    }
                }
            }
            if (sharedLogo) {
                // A single captured icon, measured in the source face's local
                // coordinates, is rendered above both material faces. Use the
                // actual layer dimensions, not an independently sized splash.
                Box(Modifier.fillMaxSize().drawWithContent {
                    val artwork = sourceLogo
                    if (!logoRecorded || artwork == null ||
                        capturedLogo.size.width <= 0 || capturedLogo.size.height <= 0) return@drawWithContent
                    val current = frame()
                    val quad = WindowsLaunchMotion.continuousLogoQuad(
                        current, source, width, height, artwork)
                    if (quad.bounds.width <= .05f) return@drawWithContent
                    val layerW = capturedLogo.size.width.toFloat()
                    val layerH = capturedLogo.size.height.toFloat()
                    logoRect[2] = layerW; logoRect[4] = layerW
                    logoRect[5] = layerH; logoRect[7] = layerH
                    quad.writeTo(logoPoints)
                    logoMatrix.reset()
                    if (logoMatrix.setPolyToPoly(logoRect, 0, logoPoints, 0, 4)) {
                        val native = drawContext.canvas.nativeCanvas
                        val checkpoint = native.save()
                        native.concat(logoMatrix)
                        drawLayer(capturedLogo)
                        native.restoreToCount(checkpoint)
                    }
                })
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
