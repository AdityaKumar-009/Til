package com.flivoro.tile8auncher

/** Repeated HOME intents are not a navigation event while Start is visible. */
internal fun shouldIgnoreSettledHome(
    resumed: Boolean, entranceReady: Boolean, internalAppOpen: Boolean,
    launchRunning: Boolean, startVisible: Boolean, startupPending: Boolean,
    stopped: Boolean = false, externalAppLaunched: Boolean = false,
): Boolean = (resumed || (!stopped && !externalAppLaunched)) && entranceReady &&
    !internalAppOpen && !launchRunning && startVisible && !startupPending
