package com.flivoro.tile8auncher.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.flivoro.tile8auncher.features.LauncherUiMode

internal data class PendingWallpaperCrop(val uri: String, val bitmap: Bitmap, val mode: LauncherUiMode)

/** One drawing routine for preview and export; the selected crop is never
 * independently recalculated from a thumbnail or gallery rectangle. */
internal fun paintWallpaperCrop(canvas: android.graphics.Canvas, source: Bitmap,
    spec: WallpaperCropSpec, width: Float, height: Float) {
    val frame = wallpaperCropFrame(source.width.toFloat(), source.height.toFloat(), width, height, spec)
    val save = canvas.save()
    canvas.clipRect(0f, 0f, width, height)
    canvas.drawColor(android.graphics.Color.BLACK)
    canvas.drawBitmap(source, null, RectF(frame.left, frame.top,
        frame.left + frame.width, frame.top + frame.height),
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    canvas.restoreToCount(save)
}

@Composable
internal fun WallpaperCropEditor() {
    val context = LocalContext.current
    val pending = StartPersonalization.pendingWallpaperCrop
    val busy = StartPersonalization.wallpaperCropBusy
    val host = LocalView.current
    val configuration = LocalConfiguration.current
    // Capture the actual launcher host aspect, not the smaller dialog viewport.
    val aspect = if (host.width > 0 && host.height > 0) host.width.toFloat() / host.height
        else configuration.screenWidthDp.toFloat().coerceAtLeast(1f) /
            configuration.screenHeightDp.toFloat().coerceAtLeast(1f)
    if (pending == null && !busy) return
    var crop by remember(pending?.uri) { mutableStateOf(WallpaperCropSpec()) }
    Dialog(onDismissRequest = {
        if (!busy) StartPersonalization.cancelWallpaperCrop(context)
    }, properties = DialogProperties(usePlatformDefaultWidth = false,
        dismissOnBackPress = !busy, dismissOnClickOutside = !busy)) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(.94f)
            .background(Color(0xFFF7F7F7)).verticalScroll(rememberScrollState())
            .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Crop Start wallpaper", color = Color(0xFF222222), fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            if (pending == null) {
                CircularProgressIndicator()
                Text("Opening picture…", color = Color(0xFF444444), modifier = Modifier.padding(12.dp))
                TextButton(onClick = { StartPersonalization.cancelWallpaperCrop(context) }) { Text("Cancel") }
            } else {
                Text("Drag to reposition. Pinch or use the slider to zoom.", color = Color(0xFF444444), fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val previewHeight = minOf(maxWidth / aspect, configuration.screenHeightDp.dp * .49f)
                    val previewWidth = previewHeight * aspect
                    Canvas(Modifier.size(previewWidth, previewHeight)
                        .clipToBounds().border(1.dp, Color(0xFF777777))
                        .testTag("wallpaper-crop-preview")
                        .pointerInput(pending.uri, busy) {
                            if (!busy) detectTransformGestures { _, pan, zoomChange, _ ->
                                if (crop.fit && zoomChange == 1f) return@detectTransformGestures
                                val next = crop.copy(fit = false,
                                    zoom = (crop.zoom * zoomChange).coerceIn(1f, 6f))
                                val frame = wallpaperCropFrame(pending.bitmap.width.toFloat(),
                                    pending.bitmap.height.toFloat(), size.width.toFloat(),
                                    size.height.toFloat(), next)
                                crop = next.copy(
                                    panX = if (frame.overflowX > 0f)
                                        (next.panX + pan.x / frame.overflowX).coerceIn(-1f, 1f) else 0f,
                                    panY = if (frame.overflowY > 0f)
                                        (next.panY + pan.y / frame.overflowY).coerceIn(-1f, 1f) else 0f)
                            }
                        }) {
                        paintWallpaperCrop(drawContext.canvas.nativeCanvas, pending.bitmap,
                            crop, size.width, size.height)
                        val shade = StartPersonalization.customWallpaperOverlay
                        if (shade > 0f) drawRect(Color.Black.copy(alpha = shade))
                    }
                }
                Slider(value = crop.zoom, onValueChange = {
                    crop = crop.copy(zoom = it, fit = false)
                }, valueRange = 1f..6f, enabled = !busy && !crop.fit,
                    modifier = Modifier.testTag("wallpaper-crop-zoom"))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(enabled = !busy, onClick = { crop = WallpaperCropSpec() }) { Text("Reset crop") }
                    TextButton(enabled = !busy, onClick = {
                        crop = WallpaperCropSpec(fit = !crop.fit)
                    }) { Text(if (crop.fit) "Fill screen" else "Fit entire picture") }
                }
                Text("This is the framing at the initial Start scroll position.",
                    fontSize = 12.sp, color = Color(0xFF555555))
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically) {
                    TextButton(enabled = !busy, onClick = {
                        StartPersonalization.cancelWallpaperCrop(context)
                    }) { Text("Cancel") }
                    Button(enabled = !busy, onClick = {
                        StartPersonalization.applyWallpaperCrop(context, crop, aspect)
                    }, modifier = Modifier.testTag("wallpaper-crop-apply")) {
                        Text(if (busy) "Applying…" else "Apply wallpaper")
                    }
                }
            }
        }
    }
}
