package com.flivoro.tile8auncher.ui.components

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.flivoro.tile8auncher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt


/**
 * Paint a moving tile as a window onto one viewport-fixed wallpaper. The tile
 * is a local rectangular mask; the shader samples WINDOW coordinates, never
 * a cropped bitmap that scales/rotates with the tile. All three skins use the
 * same image, cover scale, origin and shader projection.
 *
 * Legacy grid/crop arguments are accepted for existing callers but no longer
 * control the wallpaper's placement. Explicit canvas transforms (not visible
 * to Compose LayoutCoordinates) are composed with the actual layout geometry.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun PhoneTilePicture(
    modifier: Modifier = Modifier,
    wallpaperStyle: Int,
    tileLeftPx: Float,
    tileTopPx: Float,
    gridWidthPx: Float,
    gridHeightPx: Float,
    inverseTileProjection: ((Float, Float) -> Matrix?)? = null,
    extendOutsideGrid: Boolean = false,
    sourceCropSizePx: Size? = null,
    outerWindowTransform: ((Matrix) -> Unit)? = null,
    redrawSignal: (() -> Unit)? = null,
) {
    val host = LocalView.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val inheritedRedraw = LocalTileWallpaperRedraw.current
    val wallpaperOffset = LocalTileWallpaperOffset.current
    val windowProjection = LocalTileWallpaperWindowProjection.current
    val maskProjection = LocalTileWallpaperMaskProjection.current
    val pageSpace = LocalTileWallpaperPageSpace.current
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Observe layout changes as well as the draw-phase animation clocks.
    var placedCorners by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var planeSize by remember(host, configuration, density.density) {
        mutableStateOf(Size(
            host.width.takeIf { it > 0 }?.toFloat()
                ?: (configuration.screenWidthDp * density.density).coerceAtLeast(1f),
            host.height.takeIf { it > 0 }?.toFloat()
                ?: (configuration.screenHeightDp * density.density).coerceAtLeast(1f),
        ))
    }
    val uri = StartPersonalization.customWallpaperUri
    val bitmap = if (uri != null) {
        rememberCustomWallpaperBitmap(uri)
    } else if (wallpaperStyle > 0) {
        rememberWallpaperBitmap(wallpaperResourceId(wallpaperStyle))
    } else {
        remember(planeSize) {
            ProceduralPurpleWallpaper.bitmap(planeSize.width, planeSize.height)
        }
    }
    val overlay = if (uri != null)
        StartPersonalization.customWallpaperOverlay.coerceIn(0f, .72f) else 0f
    val shader = remember(bitmap) {
        bitmap?.let { BitmapShader(it, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR) }
    }
    val paint = remember { Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG) }
    val shade = remember { Paint() }
    val shaderMatrix = remember { Matrix() }
    val pressMask = remember { android.graphics.Path() }
    val origin = remember { IntArray(2) }
    androidx.compose.foundation.Canvas(modifier.onGloballyPositioned { measured ->
        coordinates = measured
        placedCorners = wallpaperWindowCorners(measured)
        if (host.width > 0 && host.height > 0)
            planeSize = Size(host.width.toFloat(), host.height.toFloat())
    }) {
        // Explicit reads invalidate the shader even if an ancestor's animation
        // is GPU-layer-only and does not cause a new placement callback.
        inheritedRedraw()
        redrawSignal?.invoke()
        if (placedCorners.isEmpty() || bitmap == null || shader == null) return@Canvas
        val measured = coordinates?.takeIf { it.isAttached } ?: return@Canvas
        val localToWindow = if (windowProjection != null) {
            windowProjection(size.width, size.height) ?: return@Canvas
        } else {
            val actual = (if (pageSpace != null) pageSpace.matrix(measured)
                else wallpaperWindowMatrix(measured)) ?: return@Canvas
            inverseTileProjection?.invoke(size.width, size.height)?.let { inverse ->
                val forward = Matrix()
                if (!inverse.invert(forward)) return@Canvas
                actual.preConcat(forward)
            }
            outerWindowTransform?.invoke(actual)
            actual
        }
        host.getLocationInWindow(origin)
        if (!stationaryWallpaperShaderMatrix(
                shaderMatrix, localToWindow, bitmap.width, bitmap.height,
                planeSize.width, planeSize.height, origin[0].toFloat(), origin[1].toFloat(),
                parallaxOffset = wallpaperOffset(),
            )) return@Canvas
        shader.setLocalMatrix(shaderMatrix)
        paint.shader = shader
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            // Do not concat an inverse onto the canvas: that moves the clip
            // and can be lost across Android RenderNodes. Only the shader moves.
            val checkpoint = native.save()
            // Press moves the aperture, never the shader or its bitmap.
            pressMask.reset()
            pressMask.addRect(0f, 0f, size.width, size.height, android.graphics.Path.Direction.CW)
            maskProjection?.invoke(size.width, size.height)?.let { pressMask.transform(it) }
            native.drawPath(pressMask, paint)
            if (overlay > 0f) {
                shade.color = android.graphics.Color.argb((overlay * 255).toInt(), 0, 0, 0)
                native.drawPath(pressMask, shade)
            }
            native.restoreToCount(checkpoint)
        }
        paint.shader = null
    }
}

private const val REPEATED_LAYER_WIDTHS = 3f
private const val WALLPAPER_STYLE_MIN = 0
private const val WALLPAPER_STYLE_MAX = 9

/**
 * Lightweight Windows 8.1-inspired Start wallpaper.
 *
 * Style 0 keeps the launcher's original cached vector ribbons. Styles 1..9 render the original
 * supplied stock JPEGs directly. Bitmap styles are drawn into one fixed viewport with a MIRROR
 * BitmapShader, so there is no finite moving backing layer that can ever scroll off-screen.
 *
 * The stock bitmap is aspect-preserving center-cropped (cover), which keeps its geometry correct on
 * tall portrait phones instead of independently stretching X and Y.
 */
@Composable
fun WindowsWallpaper(
    modifier: Modifier = Modifier,
    baseColor: Color = Color(0xFF23053D),
    accentColor: Color = Color(0xFF5A148C),
    highlightColor: Color = Color(0xFF8824B8),
    enabled: Boolean = true,
    scrollOffsetPx: () -> Float = { 0f },
    wallpaperStyle: Int = 0,
    allowCustomWallpaper: Boolean = true,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewportWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val selectedStyle = wallpaperStyle.coerceIn(WALLPAPER_STYLE_MIN, WALLPAPER_STYLE_MAX)

        WallpaperBase(baseColor = baseColor)

        val customWallpaperUri = StartPersonalization.customWallpaperUri.takeIf { allowCustomWallpaper }
        val customBitmap = if (customWallpaperUri != null) {
            rememberCustomWallpaperBitmap(customWallpaperUri)
        } else {
            null
        }

        if (customWallpaperUri != null) {
            // Never fall through to a stock wallpaper while the selected custom image is decoding.
            // LauncherImageCache normally provides either the full bitmap or a same-aspect disk
            // preview immediately; if neither exists yet, the stable base stays on screen for the
            // few decode frames instead of producing a visible zoom/style jump after unlock.
            if (customBitmap != null) {
                BitmapWallpaper(
                    bitmap = customBitmap,
                    enabled = enabled,
                    scrollOffsetPx = scrollOffsetPx,
                )
            }
            val overlay = StartPersonalization.customWallpaperOverlay.coerceIn(0f, 0.72f)
            if (overlay > 0.001f) {
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            onDrawBehind { drawRect(Color.Black.copy(alpha = overlay)) }
                        },
                )
            }
        } else if (selectedStyle == 0) {
            PurpleGlowLayer(
                viewportWidthDp = maxWidth,
                viewportWidthPx = viewportWidthPx,
                enabled = enabled,
                scrollOffsetPx = scrollOffsetPx,
            )
            PurpleRibbonLayer(
                viewportWidthDp = maxWidth,
                viewportWidthPx = viewportWidthPx,
                enabled = enabled,
                scrollOffsetPx = scrollOffsetPx,
                accentColor = accentColor,
                highlightColor = highlightColor,
            )
            PurpleHighlightLayer(
                viewportWidthDp = maxWidth,
                viewportWidthPx = viewportWidthPx,
                enabled = enabled,
                scrollOffsetPx = scrollOffsetPx,
                accentColor = accentColor,
                highlightColor = highlightColor,
            )
        } else {
            val bitmap = rememberWallpaperBitmap(wallpaperResourceId(selectedStyle))
            if (bitmap != null) {
                BitmapWallpaper(
                    bitmap = bitmap,
                    enabled = enabled,
                    scrollOffsetPx = scrollOffsetPx,
                )
            }
        }
    }
}

@Composable
private fun WallpaperBase(baseColor: Color) {
    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val baseBrush = Brush.linearGradient(
                    colors = listOf(
                        baseColor,
                        Color(0xFF140224),
                        Color(0xFF0C0117),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                onDrawBehind {
                    drawRect(brush = baseBrush, size = size)
                }
            },
    )
}

@Composable
private fun PurpleGlowLayer(
    viewportWidthDp: Dp,
    viewportWidthPx: Float,
    enabled: Boolean,
    scrollOffsetPx: () -> Float,
) {
    Spacer(
        modifier = Modifier
            .repeatingWallpaperLayer(
                viewportWidthDp = viewportWidthDp,
                viewportWidthPx = viewportWidthPx,
                enabled = enabled,
                scrollOffsetPx = scrollOffsetPx,
                rate = WallpaperParallax.GLOW_RATE,
            )
            .drawWithCache {
                val tileWidth = viewportWidthPx
                val tileHeight = size.height
                val origins = tileOrigins(tileWidth)
                val mirrored = tileMirrors()
                val centers = Array(origins.size) { index ->
                    Offset(
                        x = tileX(origins[index], tileWidth, 0.15f, mirrored[index]),
                        y = tileHeight * 0.20f,
                    )
                }
                val brushes = Array(origins.size) { index ->
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF4A0E72).copy(alpha = 0.35f),
                            Color.Transparent,
                        ),
                        center = centers[index],
                        radius = tileWidth * 0.60f,
                    )
                }

                onDrawBehind {
                    for (index in centers.indices) {
                        drawCircle(
                            brush = brushes[index],
                            center = centers[index],
                            radius = tileWidth * 0.60f,
                        )
                    }
                }
            },
    )
}

@Composable
private fun PurpleRibbonLayer(
    viewportWidthDp: Dp,
    viewportWidthPx: Float,
    enabled: Boolean,
    scrollOffsetPx: () -> Float,
    accentColor: Color,
    highlightColor: Color,
) {
    Spacer(
        modifier = Modifier
            .repeatingWallpaperLayer(
                viewportWidthDp = viewportWidthDp,
                viewportWidthPx = viewportWidthPx,
                enabled = enabled,
                scrollOffsetPx = scrollOffsetPx,
                rate = WallpaperParallax.RIBBON_RATE,
            )
            .drawWithCache {
                val tileWidth = viewportWidthPx
                val tileHeight = size.height
                val origins = tileOrigins(tileWidth)
                val mirrored = tileMirrors()
                val paths = Array(origins.size) { index ->
                    mainRibbonPath(
                        tileWidth = tileWidth,
                        tileHeight = tileHeight,
                        originX = origins[index],
                        mirrored = mirrored[index],
                    )
                }
                val brushes = Array(origins.size) { index ->
                    mainRibbonBrush(
                        tileWidth = tileWidth,
                        tileHeight = tileHeight,
                        originX = origins[index],
                        mirrored = mirrored[index],
                        accentColor = accentColor,
                        highlightColor = highlightColor,
                    )
                }

                onDrawBehind {
                    for (index in paths.indices) {
                        drawPath(path = paths[index], brush = brushes[index])
                    }
                }
            },
    )
}

@Composable
private fun PurpleHighlightLayer(
    viewportWidthDp: Dp,
    viewportWidthPx: Float,
    enabled: Boolean,
    scrollOffsetPx: () -> Float,
    accentColor: Color,
    highlightColor: Color,
) {
    Spacer(
        modifier = Modifier
            .repeatingWallpaperLayer(
                viewportWidthDp = viewportWidthDp,
                viewportWidthPx = viewportWidthPx,
                enabled = enabled,
                scrollOffsetPx = scrollOffsetPx,
                rate = WallpaperParallax.HIGHLIGHT_RATE,
            )
            .drawWithCache {
                val tileWidth = viewportWidthPx
                val tileHeight = size.height
                val origins = tileOrigins(tileWidth)
                val mirrored = tileMirrors()
                val paths = Array(origins.size) { index ->
                    highlightRibbonPath(
                        tileWidth = tileWidth,
                        tileHeight = tileHeight,
                        originX = origins[index],
                        mirrored = mirrored[index],
                    )
                }
                val brushes = Array(origins.size) { index ->
                    highlightRibbonBrush(
                        tileWidth = tileWidth,
                        tileHeight = tileHeight,
                        originX = origins[index],
                        mirrored = mirrored[index],
                        accentColor = accentColor,
                        highlightColor = highlightColor,
                    )
                }

                onDrawBehind {
                    for (index in paths.indices) {
                        drawPath(path = paths[index], brush = brushes[index])
                    }
                }
            },
    )
}

/**
 * One fixed full-screen shader draw. MIRROR provides an infinite, pixel-continuous horizontal
 * repeat. Only the local shader matrix changes with parallax, so even very long scrolls cannot
 * reveal an empty layer.
 */
@Composable
private fun BitmapWallpaper(
    bitmap: Bitmap,
    enabled: Boolean,
    scrollOffsetPx: () -> Float,
) {
    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val shader = BitmapShader(
                    bitmap,
                    Shader.TileMode.MIRROR,
                    Shader.TileMode.CLAMP,
                )
                val paint = Paint(
                    Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG,
                ).apply {
                    style = Paint.Style.FILL
                    this.shader = shader
                }
                val shaderMatrix = Matrix()
                val matrixValues = FloatArray(9)

                onDrawBehind {
                    val viewportWidth = size.width.coerceAtLeast(1f)
                    val viewportHeight = size.height.coerceAtLeast(1f)
                    val sourceWidth = bitmap.width.toFloat().coerceAtLeast(1f)
                    val sourceHeight = bitmap.height.toFloat().coerceAtLeast(1f)

                    // Aspect-preserving cover: never distort the 4:3 Windows artwork on portrait.
                    val scale = max(viewportWidth / sourceWidth, viewportHeight / sourceHeight)
                    val renderedWidth = sourceWidth * scale
                    val renderedHeight = sourceHeight * scale
                    val centerX = (viewportWidth - renderedWidth) / 2f
                    val centerY = (viewportHeight - renderedHeight) / 2f

                    val rawTranslation = if (enabled) {
                        WallpaperParallax.translationX(
                            scrollOffsetPx = scrollOffsetPx(),
                            rate = WallpaperParallax.IMAGE_RATE,
                        )
                    } else {
                        0f
                    }
                    // A MIRROR shader repeats exactly every two rendered source widths. Wrapping
                    // by that exact period is visually identical but keeps the matrix numerically
                    // small forever.
                    val phaseTranslation = WallpaperParallax.wrapTranslationX(
                        linearTranslationPx = rawTranslation,
                        repeatPeriodPx = (renderedWidth * 2f).coerceAtLeast(1f),
                    )

                    matrixValues[0] = scale
                    matrixValues[1] = 0f
                    matrixValues[2] = centerX + phaseTranslation
                    matrixValues[3] = 0f
                    matrixValues[4] = scale
                    matrixValues[5] = centerY
                    matrixValues[6] = 0f
                    matrixValues[7] = 0f
                    matrixValues[8] = 1f
                    shaderMatrix.setValues(matrixValues)
                    shader.setLocalMatrix(shaderMatrix)

                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawRect(
                            0f,
                            0f,
                            viewportWidth,
                            viewportHeight,
                            paint,
                        )
                    }
                }
            },
    )
}

private fun Modifier.repeatingWallpaperLayer(
    viewportWidthDp: Dp,
    viewportWidthPx: Float,
    enabled: Boolean,
    scrollOffsetPx: () -> Float,
    rate: Float,
): Modifier = requiredWidth(viewportWidthDp * REPEATED_LAYER_WIDTHS)
    .fillMaxHeight()
    .offset { IntOffset(-viewportWidthPx.roundToInt(), 0) }
    .graphicsLayer {
        translationX = if (enabled) {
            WallpaperParallax.repeatingTranslationX(
                scrollOffsetPx = scrollOffsetPx(),
                rate = rate,
                repeatPeriodPx = viewportWidthPx * 2f,
            )
        } else {
            0f
        }
    }

private fun tileOrigins(tileWidth: Float): FloatArray = floatArrayOf(
    -tileWidth,
    0f,
    tileWidth,
    tileWidth * 2f,
)

private fun tileMirrors(): BooleanArray = booleanArrayOf(false, true, false, true)

private fun tileX(
    originX: Float,
    tileWidth: Float,
    fraction: Float,
    mirrored: Boolean,
): Float = originX + (if (mirrored) 1f - fraction else fraction) * tileWidth

private fun mainRibbonPath(
    tileWidth: Float,
    tileHeight: Float,
    originX: Float,
    mirrored: Boolean,
): Path = Path().apply {
    moveTo(tileX(originX, tileWidth, 0.35f, mirrored), 0f)
    cubicTo(
        tileX(originX, tileWidth, 0.45f, mirrored), tileHeight * 0.30f,
        tileX(originX, tileWidth, 0.75f, mirrored), tileHeight * 0.50f,
        tileX(originX, tileWidth, 0.60f, mirrored), tileHeight,
    )
    lineTo(tileX(originX, tileWidth, 0.90f, mirrored), tileHeight)
    cubicTo(
        tileX(originX, tileWidth, 0.95f, mirrored), tileHeight * 0.45f,
        tileX(originX, tileWidth, 0.65f, mirrored), tileHeight * 0.20f,
        tileX(originX, tileWidth, 0.55f, mirrored), 0f,
    )
    close()
}

private fun mainRibbonBrush(
    tileWidth: Float,
    tileHeight: Float,
    originX: Float,
    mirrored: Boolean,
    accentColor: Color,
    highlightColor: Color,
): Brush {
    val startFraction = if (mirrored) 0.65f else 0.35f
    val endFraction = if (mirrored) 0.25f else 0.75f
    return Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = 0.45f),
            highlightColor.copy(alpha = 0.35f),
            Color(0xFF32094D).copy(alpha = 0.20f),
        ),
        start = Offset(originX + tileWidth * startFraction, 0f),
        end = Offset(originX + tileWidth * endFraction, tileHeight),
    )
}

private fun highlightRibbonPath(
    tileWidth: Float,
    tileHeight: Float,
    originX: Float,
    mirrored: Boolean,
): Path = Path().apply {
    moveTo(tileX(originX, tileWidth, 0.48f, mirrored), 0f)
    cubicTo(
        tileX(originX, tileWidth, 0.58f, mirrored), tileHeight * 0.25f,
        tileX(originX, tileWidth, 0.82f, mirrored), tileHeight * 0.45f,
        tileX(originX, tileWidth, 0.72f, mirrored), tileHeight,
    )
    lineTo(tileX(originX, tileWidth, 1f, mirrored), tileHeight)
    lineTo(tileX(originX, tileWidth, 1f, mirrored), 0f)
    close()
}

private fun highlightRibbonBrush(
    tileWidth: Float,
    tileHeight: Float,
    originX: Float,
    mirrored: Boolean,
    accentColor: Color,
    highlightColor: Color,
): Brush {
    val startFraction = 0.50f
    val endFraction = if (mirrored) 0f else 1f
    return Brush.linearGradient(
        colors = listOf(
            highlightColor.copy(alpha = 0.25f),
            accentColor.copy(alpha = 0.15f),
            Color.Transparent,
        ),
        start = Offset(originX + tileWidth * startFraction, 0f),
        end = Offset(originX + tileWidth * endFraction, tileHeight),
    )
}

private fun wallpaperResourceId(style: Int): Int = when (style) {
    1 -> R.drawable.start_wallpaper_1
    2 -> R.drawable.start_wallpaper_2
    3 -> R.drawable.start_wallpaper_3
    4 -> R.drawable.start_wallpaper_4
    5 -> R.drawable.start_wallpaper_5
    6 -> R.drawable.start_wallpaper_6
    7 -> R.drawable.start_wallpaper_7
    8 -> R.drawable.start_wallpaper_8
    9 -> R.drawable.start_wallpaper_9
    else -> 0
}

@Composable
private fun rememberCustomWallpaperBitmap(uriString: String): Bitmap? {
    val context = LocalContext.current
    // Reading a cached bitmap is immediate; disk-preview decode must not run
    // in a Compose initializer on the main thread.
    val initial = remember(context, uriString) {
        LauncherImageCache.peek(uriString)
    }
    // A producer restart does not reset produceState's remembered value.
    return key(context, uriString) {
        produceState<Bitmap?>(initial) {
            if (initial == null) {
                value = withContext(Dispatchers.IO) {
                    LauncherImageCache.peekOrPreview(context, uriString)
                }
            }
            val full = withContext(Dispatchers.IO) {
                LauncherImageCache.getOrDecode(context, uriString, maxSide = 2560)
            }
            if (full != null) value = full
        }.value
    }
}

@Composable
private fun rememberWallpaperBitmap(resourceId: Int): Bitmap? {
    val resources = LocalContext.current.resources
    val cachedBitmap = WallpaperBitmapCache.peek(resourceId)
    return key(resources, resourceId) {
        produceState<Bitmap?>(cachedBitmap) {
            value = withContext(Dispatchers.IO) {
                WallpaperBitmapCache.getOrDecode(resources, resourceId)
            }
        }.value
    }
}

/** Keeps decoded full-size wallpaper bitmaps bounded while avoiding decode on the UI thread. */
private object WallpaperBitmapCache {
    private const val MAX_CACHE_BYTES = 12 * 1024 * 1024

    private val cache = BitmapDecodeCache<Int>(MAX_CACHE_BYTES)

    fun peek(resourceId: Int): Bitmap? = cache.peek(resourceId)

    fun getOrDecode(resources: Resources, resourceId: Int): Bitmap? = cache.getOrDecode(resourceId) {
        BitmapFactory.decodeResource(
            resources,
            resourceId,
            BitmapFactory.Options().apply {
                inScaled = false
                inPreferredConfig = Bitmap.Config.ARGB_8888
            },
        )
    }
}
