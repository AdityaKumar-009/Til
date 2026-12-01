package com.flivoro.tile8auncher.ui.components

import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Scroll mutations are mutually exclusive: a fling, gesture, or another animation can
 * cancel animateToOrigin before reaching zero. Isolate that mutation in a child so its
 * cancellation does not consume the Home request. Parent cancellation still propagates;
 * the caller keeps its request pending until the workspace becomes usable again.
 */
internal suspend fun awaitHomeScrollOrigin(
    atOrigin: () -> Boolean,
    isScrolling: () -> Boolean,
    animateToOrigin: suspend () -> Unit,
) = coroutineScope {
    while (!atOrigin() || isScrolling()) {
        if (!atOrigin()) {
            launch { animateToOrigin() }.join()
        }
        // Give any competing scroll/gesture a frame to release its mutation.
        withFrameNanos { }
    }
}
