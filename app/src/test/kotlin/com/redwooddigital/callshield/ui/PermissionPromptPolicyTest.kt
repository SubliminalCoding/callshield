package com.redwooddigital.callshield.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionPromptPolicyTest {

    @Test
    fun grantedIsGranted() {
        assertEquals(
            PermissionPromptOutcome.GRANTED,
            permissionPromptOutcome(granted = true, showRationale = false),
        )
    }

    @Test
    fun deniedButCanAskAgainRetries() {
        assertEquals(
            PermissionPromptOutcome.CAN_RETRY,
            permissionPromptOutcome(granted = false, showRationale = true),
        )
    }

    /**
     * Regression for callshield-2ek: a still-denied permission with no rationale
     * is a permanent denial — the user must be routed to app settings, not left
     * tapping a dead Grant button.
     */
    @Test
    fun permanentlyDeniedDirectsToSettings() {
        assertEquals(
            PermissionPromptOutcome.DIRECT_TO_SETTINGS,
            permissionPromptOutcome(granted = false, showRationale = false),
        )
    }

    @Test
    fun automaticPermanentDenialDoesNotDirectToSettings() {
        assertEquals(
            false,
            shouldDirectToSettings(
                userInitiated = false,
                outcome = PermissionPromptOutcome.DIRECT_TO_SETTINGS,
            ),
        )
    }

    @Test
    fun userInitiatedPermanentDenialDirectsToSettings() {
        assertEquals(
            true,
            shouldDirectToSettings(
                userInitiated = true,
                outcome = PermissionPromptOutcome.DIRECT_TO_SETTINGS,
            ),
        )
    }
}
