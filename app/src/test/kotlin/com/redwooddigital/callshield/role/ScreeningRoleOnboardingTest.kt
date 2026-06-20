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

        assertEquals("CallShield is on", ui.title)
        assertEquals("On", ui.actionText)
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

        assertEquals("Turn on CallShield", ui.title)
        assertEquals("Turn on", ui.actionText)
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

        assertEquals("CallShield is off", ui.title)
        assertEquals("Try again", ui.actionText)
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

        assertEquals("Call protection is unavailable here", ui.title)
        assertEquals("Unavailable", ui.actionText)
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
