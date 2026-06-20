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
        assertEquals("Screening is on", ui.actionText)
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

        assertEquals("Call screening is off", ui.title)
        assertEquals("Turn on screening", ui.actionText)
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

        assertEquals("Call screening is off", ui.title)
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
        assertEquals("Unavailable here", ui.actionText)
        assertFalse(ui.actionEnabled)
        assertGrapheneOsProfileGuidance(ui)
    }

    private fun assertGrapheneOsProfileGuidance(ui: ScreeningRoleUi) {
        assertTrue(ui.profileGuidance.contains("owner profile"))
        assertTrue(ui.profileGuidance.contains("secondary profile"))
        assertTrue(ui.profileGuidance.contains("profile currently on screen"))
        assertTrue(ui.profileGuidance.contains("secondary profile in the background will not screen"))
    }
}
