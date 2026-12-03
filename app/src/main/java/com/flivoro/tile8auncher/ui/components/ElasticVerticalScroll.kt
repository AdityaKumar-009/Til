package com.flivoro.tile8auncher.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Shared momentum spring, with the classic Lumia stretch and pull-to-search. */
@Composable
fun Modifier.elasticVerticalScroll(
    scrollState: ScrollableState,
    resistance: Float = .52f,
    maxOverscroll: Dp = 112.dp,
    classicPhonePhysics: Boolean = false,
    onTopPullRelease: (() -> Unit)? = null,
    enabled: Boolean = true,
): Modifier = elasticEdgeScroll(
    scrollState = scrollState,
    horizontal = false,
    resistance = if (classicPhonePhysics) resistance * 1.5f else resistance,
    maxOverscroll = maxOverscroll,
    classicPhone = classicPhonePhysics,
    onTopPullRelease = onTopPullRelease,
    enabled = enabled,
)
