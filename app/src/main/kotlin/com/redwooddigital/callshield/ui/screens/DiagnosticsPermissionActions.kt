package com.redwooddigital.callshield.ui.screens

/**
 * Pure handler for a diagnostics permission-grant result. Extracted from the
 * Compose launcher callback so the "grant READ_CONTACTS -> reload screening
 * rules" contract is unit-testable without a device (callshield-1n2).
 *
 * No Android imports on purpose — the composable injects the side effects.
 */
internal fun onDiagnosticsContactsResult(
    granted: Boolean,
    bumpStatus: () -> Unit,
    refreshScreeningRules: () -> Unit,
    refreshState: () -> Unit,
) {
    // Always re-read the on-screen status row after any result.
    bumpStatus()
    // Only when newly granted do we need to reload rules so the BlockDecider
    // cache picks up the now-visible saved contacts in this same session; a
    // denial leaves the existing rules unchanged.
    if (granted) {
        refreshScreeningRules()
        refreshState()
    }
}
