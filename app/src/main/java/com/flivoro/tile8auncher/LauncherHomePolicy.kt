package com.flivoro.tile8auncher

/** Repeated HOME on visible Start bypasses navigation; callers may scroll to origin. */
internal fun shouldIgnoreSettledHome(
    resumed: Boolean, entranceReady: Boolean, internalAppOpen: Boolean,
    launchRunning: Boolean, startVisible: Boolean, startupPending: Boolean,
    stopped: Boolean = false, externalAppLaunched: Boolean = false,
): Boolean = (resumed || (!stopped && !externalAppLaunched)) && entranceReady &&
    !internalAppOpen && !launchRunning && startVisible && !startupPending


internal enum class HomeLaunchAction { REVERSE_UNFINISHED, DEFAULT_START, NORMAL_NAVIGATION }

/** Handoff completion takes precedence over an overlay still being visible. */
internal fun homeLaunchAction(
    launchRunning: Boolean, handoffPending: Boolean, storyReturnPending: Boolean,
    externalAppLaunched: Boolean = false, internalAppOpen: Boolean = false,
): HomeLaunchAction = when {
    handoffPending || storyReturnPending || externalAppLaunched || internalAppOpen ->
        HomeLaunchAction.DEFAULT_START
    launchRunning -> HomeLaunchAction.REVERSE_UNFINISHED
    else -> HomeLaunchAction.NORMAL_NAVIGATION
}

/** Ignore a completion from a canceled, reversed, or already-dispatched launch. */
internal fun canDispatchForwardLaunch(
    running: Boolean, forward: Boolean, sourceMatches: Boolean, handoffPending: Boolean,
): Boolean = running && forward && sourceMatches && !handoffPending
