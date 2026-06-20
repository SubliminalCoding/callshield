package com.redwooddigital.callshield.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class DiagnosticsPermissionActionsTest {
    @Test
    fun contactsGrantRefreshesStatusRulesAndSharedState() {
        val events = mutableListOf<String>()

        onDiagnosticsContactsResult(
            granted = true,
            bumpStatus = { events += "status" },
            refreshScreeningRules = { events += "rules" },
            refreshState = { events += "state" },
        )

        assertEquals(listOf("status", "rules", "state"), events)
    }

    @Test
    fun contactsDenialOnlyRefreshesStatus() {
        val events = mutableListOf<String>()

        onDiagnosticsContactsResult(
            granted = false,
            bumpStatus = { events += "status" },
            refreshScreeningRules = { events += "rules" },
            refreshState = { events += "state" },
        )

        assertEquals(listOf("status"), events)
    }
}
