package com.redwooddigital.callshield.backup

import com.redwooddigital.callshield.data.StoredNumberInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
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
            writes = { events += "writes"; BackupImportWriteSummary(successful = 1, failed = 0) },
            refreshRules = { events += "refresh"; true },
        )

        assertEquals(listOf("writes", "refresh"), events)
        assertEquals(BackupImportWriteSummary(successful = 1, failed = 0), result)
    }

    @Test
    fun refreshFailurePreventsSuccessResult() {
        var rolledBack = false
        val thrown = assertThrows(IllegalStateException::class.java) {
            BackupImportPolicy.finalizeImport(
                writes = { BackupImportWriteSummary(successful = 1, failed = 0) },
                refreshRules = { false },
                rollback = { rolledBack = true },
            )
        }

        assertEquals("Imported rules could not be loaded for screening.", thrown.message)
        assertEquals(true, rolledBack)
    }

    @Test
    fun refreshFailureHappensAfterWritesHaveRun() {
        var writesRan = false
        var rolledBack = false

        assertThrows(IllegalStateException::class.java) {
            BackupImportPolicy.finalizeImport(
                writes = {
                    writesRan = true
                    BackupImportWriteSummary(successful = 1, failed = 0)
                },
                refreshRules = { false },
                rollback = { rolledBack = true },
            )
        }

        assertEquals(true, writesRan)
        assertEquals(true, rolledBack)
    }

    @Test
    fun writeFailureAlsoRollsBackPartialMutation() {
        var rolledBack = false
        val thrown = assertThrows(IllegalStateException::class.java) {
            BackupImportPolicy.finalizeImport(
                writes = { throw IllegalStateException("partial write failed") },
                refreshRules = { true },
                rollback = { rolledBack = true },
            )
        }

        assertEquals("partial write failed", thrown.message)
        assertEquals(true, rolledBack)
    }

    @Test
    fun countsOnlySuccessfulWrites() {
        val good = entry(normalized = "+15551234567", display = "+15551234567")
        val bad = entry(normalized = "5551234567", display = "555-123-4567")

        val result = BackupImportPolicy.writeEntries(listOf(good, bad)) { _, raw ->
            StoredNumberInput.normalizedOrNull(raw) != null
        }

        assertEquals(BackupImportWriteSummary(successful = 1, failed = 1), result)
    }

    @Test
    fun rejectsUnsupportedListTypesBeforeWriting() {
        val unknown = entry(normalized = "+15551234567", display = "+15551234567")
            .copy(listType = "mystery")
        var writes = 0

        val result = BackupImportPolicy.writeEntries(listOf(unknown)) { _, _ ->
            writes++
            true
        }

        assertEquals(0, writes)
        assertEquals(BackupImportWriteSummary(successful = 0, failed = 1), result)
    }
}
