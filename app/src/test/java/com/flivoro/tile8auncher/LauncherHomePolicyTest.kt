package com.flivoro.tile8auncher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherHomePolicyTest {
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
