package com.redwooddigital.callshield.role

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreeningRoleOnboardingTest {
    @Test
    fun heldRoleShowsActiveStateAndDisablesRequest() {
        val ui = ScreeningRoleOnboarding.render(
            ScreeningRoleState(
                isAvailable = true,
                isHeld = true,
                requestWasDenied = false,
            )
        )

        assertEquals("Call screening is active", ui.title)
        assertEquals("Role granted", ui.actionText)
        assertFalse(ui.actionEnabled)
        assertGrapheneOsProfileGuidance(ui)
    }

    @Test
    fun missingRoleShowsInitialGrantAction() {
        val ui = ScreeningRoleOnboarding.render(
            ScreeningRoleState(
                isAvailable = true,
                isHeld = false,
                requestWasDenied = false,
            )
        )

        assertEquals("Call screening not granted", ui.title)
        assertEquals("Grant role", ui.actionText)
        assertTrue(ui.actionEnabled)
        assertGrapheneOsProfileGuidance(ui)
    }

    @Test
    fun deniedRoleCanBeRequestedAgain() {
        val ui = ScreeningRoleOnboarding.render(
            ScreeningRoleState(
                isAvailable = true,
                isHeld = false,
                requestWasDenied = true,
            )
        )

        assertEquals("Call screening not granted", ui.title)
        assertEquals("Request again", ui.actionText)
        assertTrue(ui.actionEnabled)
        assertGrapheneOsProfileGuidance(ui)
    }

    @Test
    fun unavailableRoleDisablesRequest() {
        val ui = ScreeningRoleOnboarding.render(
            ScreeningRoleState(
                isAvailable = false,
                isHeld = false,
                requestWasDenied = false,
            )
        )

        assertEquals("Call screening unavailable", ui.title)
        assertEquals("Role unavailable", ui.actionText)
        assertFalse(ui.actionEnabled)
        assertGrapheneOsProfileGuidance(ui)
    }

    private fun assertGrapheneOsProfileGuidance(ui: ScreeningRoleUi) {
        assertTrue(ui.profileGuidance.contains("owner profile"))
        assertTrue(ui.profileGuidance.contains("secondary profile"))
        assertTrue(ui.profileGuidance.contains("foreground profile"))
        assertTrue(ui.profileGuidance.contains("backgrounded secondary profile will not screen"))
    }
}
