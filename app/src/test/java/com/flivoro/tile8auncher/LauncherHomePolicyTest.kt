package com.flivoro.tile8auncher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherHomePolicyTest {
    @Test fun homeAbandonsEveryPhaseOfAppLaunch() {
        assertTrue(homeInterruptsLaunch(true, false, false))
        assertTrue(homeInterruptsLaunch(false, true, false))
        assertTrue(homeInterruptsLaunch(false, false, true))
        assertFalse(homeInterruptsLaunch(false, false, false))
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
