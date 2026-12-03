package com.flivoro.tile8auncher.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Desktop Start/All Apps share the real consumed wallpaper coordinate. */
@Composable
fun Modifier.elasticHorizontalScroll(
    scrollState: ScrollableState,
    resistance: Float = .52f,
    maxOverscroll: Dp = 112.dp,
): Modifier = elasticEdgeScroll(
    scrollState = scrollState,
    horizontal = true, resistance = resistance, maxOverscroll = maxOverscroll,
    onContentConsumed = SharedWallpaperScroll::onContentConsumed,
)
