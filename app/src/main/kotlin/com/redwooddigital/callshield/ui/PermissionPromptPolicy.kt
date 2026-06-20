package com.redwooddigital.callshield.ui

/** What to do after a runtime-permission request returns. */
enum class PermissionPromptOutcome { GRANTED, CAN_RETRY, DIRECT_TO_SETTINGS }

/**
 * Pure, JVM-testable decision for a permission-prompt result. A permanent denial
 * — Android shows no dialog and `shouldShowRequestPermissionRationale` is false
 * for a still-denied permission — must route the user to app settings instead of
 * leaving a dead "Grant" button (callshield-2ek).
 *
 * No Android imports on purpose; the caller supplies `granted` and `showRationale`.
 */
fun permissionPromptOutcome(granted: Boolean, showRationale: Boolean): PermissionPromptOutcome =
    when {
        granted -> PermissionPromptOutcome.GRANTED
        showRationale -> PermissionPromptOutcome.CAN_RETRY
        else -> PermissionPromptOutcome.DIRECT_TO_SETTINGS
    }
