package com.redwooddigital.callshield.backup

import com.redwooddigital.callshield.data.StoredNumberInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class BackupImportPolicyTest {

    private fun entry(normalized: String, display: String) = BackupEntry(
        listType = "blocked",
        normalizedNumber = normalized,
        displayNumber = display,
        label = null,
        createdAtEpochMillis = 0L,
    )

    /**
     * Regression for callshield-kn7: an entry with local-format display text must
     * be persisted from its E.164 normalizedNumber, which the repository accepts —
     * persisting from the display string ("(555) 123-4567") was silently rejected.
     */
    @Test
    fun persistsFromNormalizedNotLocalDisplay() {
        val e = entry(normalized = "+15551234567", display = "(555) 123-4567")

        val raw = BackupImportPolicy.rawForUpsert(e)

        assertEquals("+15551234567", raw)
        // The chosen raw must survive the repository's E.164 validation.
        assertNotNull(StoredNumberInput.normalizedOrNull(raw))
    }

    @Test
    fun fallsBackToDisplayWhenNormalizedBlank() {
        val e = entry(normalized = "", display = "+15551234567")
        assertEquals("+15551234567", BackupImportPolicy.rawForUpsert(e))
    }

    /**
     * Regression for callshield-2np: rules must be refreshed (to completion)
     * before the import result is produced, so success is never reported while the
     * screening cache is stale.
     */
    @Test
    fun refreshesRulesBeforeReturningResult() {
        val events = mutableListOf<String>()

        val result = BackupImportPolicy.finalizeImport(
            writes = { events += "writes"; "done" },
            refreshRules = { events += "refresh" },
        )

        assertEquals(listOf("writes", "refresh"), events)
        assertEquals("done", result)
    }
}
