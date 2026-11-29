package com.flivoro.tile8auncher

/** Repeated HOME intents are not a navigation event while Start is visible. */
internal fun shouldIgnoreSettledHome(
    resumed: Boolean, entranceReady: Boolean, internalAppOpen: Boolean,
    launchRunning: Boolean, startVisible: Boolean, startupPending: Boolean,
    stopped: Boolean = false, externalAppLaunched: Boolean = false,
): Boolean = (resumed || (!stopped && !externalAppLaunched)) && entranceReady &&
    !internalAppOpen && !launchRunning && startVisible && !startupPending


/** HOME abandons any old launch scene, including a completed external handoff
 * and a saved Story return. It is never an instruction to run Back motion. */
internal fun homeInterruptsLaunch(
    launchRunning: Boolean, handoffPending: Boolean, storyReturnPending: Boolean,
): Boolean = launchRunning || handoffPending || storyReturnPending

/** Ignore a completion from a canceled, reversed, or already-dispatched launch. */
internal fun canDispatchForwardLaunch(
    running: Boolean, forward: Boolean, sourceMatches: Boolean, handoffPending: Boolean,
): Boolean = running && forward && sourceMatches && !handoffPending
