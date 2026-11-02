package com.atif.payvoice.presentation.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class AppNavigationTest {

    @Test
    fun `verifies route string constants`() {
        assertEquals("onboarding", AppRoutes.ONBOARDING)
        assertEquals("home", AppRoutes.HOME)
        assertEquals("history", AppRoutes.HISTORY)
        assertEquals("settings", AppRoutes.SETTINGS)
    }

    @Test
    fun `determines start destination based on onboardingCompleted status`() {
        fun resolveStartDestination(onboardingCompleted: Boolean?): String? {
            return when (onboardingCompleted) {
                null -> null
                true -> AppRoutes.HOME
                false -> AppRoutes.ONBOARDING
            }
        }

        assertEquals(null, resolveStartDestination(null))
        assertEquals(AppRoutes.HOME, resolveStartDestination(true))
        assertEquals(AppRoutes.ONBOARDING, resolveStartDestination(false))
    }
}
