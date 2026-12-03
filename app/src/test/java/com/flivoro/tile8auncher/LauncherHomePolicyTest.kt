package com.flivoro.tile8auncher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherHomePolicyTest {
    @Test fun homeDistinguishesUnfinishedLaunchFromCompletedHandoff() {
        org.junit.Assert.assertEquals(HomeLaunchAction.REVERSE_UNFINISHED, homeLaunchAction(true, false, false))
        org.junit.Assert.assertEquals(HomeLaunchAction.DEFAULT_START, homeLaunchAction(true, true, false))
        org.junit.Assert.assertEquals(HomeLaunchAction.DEFAULT_START, homeLaunchAction(false, true, false))
        org.junit.Assert.assertEquals(HomeLaunchAction.DEFAULT_START, homeLaunchAction(false, false, true))
        org.junit.Assert.assertEquals(HomeLaunchAction.DEFAULT_START, homeLaunchAction(true, false, true))
        org.junit.Assert.assertEquals(HomeLaunchAction.DEFAULT_START,
            homeLaunchAction(false, false, false, externalAppLaunched = true))
        org.junit.Assert.assertEquals(HomeLaunchAction.DEFAULT_START,
            homeLaunchAction(true, false, false, internalAppOpen = true))
        org.junit.Assert.assertEquals(HomeLaunchAction.NORMAL_NAVIGATION, homeLaunchAction(false, false, false))
    }

    @Test fun staleOrReversedAnimationCannotDispatchAnApp() {
        assertTrue(canDispatchForwardLaunch(true, true, true, false))
        assertFalse(canDispatchForwardLaunch(false, true, true, false))
        assertFalse(canDispatchForwardLaunch(true, false, true, false))
        assertFalse(canDispatchForwardLaunch(true, true, false, false))
        assertFalse(canDispatchForwardLaunch(true, true, true, true))
    }

    @Test fun repeatedHomeOnStartIsIgnored() {
        assertTrue(shouldIgnoreSettledHome(true, true, false, false, true, false))
        assertTrue(shouldIgnoreSettledHome(false, true, false, false, true, false))
    }

    @Test fun homeStillReturnsFromAppsSettingsAndColdStart() {
        assertFalse(shouldIgnoreSettledHome(true, true, false, false, false, false))
        assertFalse(shouldIgnoreSettledHome(true, true, true, false, true, false))
        assertFalse(shouldIgnoreSettledHome(true, true, false, true, true, false))
        assertFalse(shouldIgnoreSettledHome(false, true, false, false, true, false, stopped = true))
        assertFalse(shouldIgnoreSettledHome(false, true, false, false, true, false, externalAppLaunched = true))
        assertFalse(shouldIgnoreSettledHome(true, false, false, false, true, true))
    }
}
