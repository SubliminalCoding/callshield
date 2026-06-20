package com.redwooddigital.callshield.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupMergeTest {

    private fun entry(listType: String, normalized: String, display: String = normalized) =
        BackupEntry(listType, normalized, display, null, 0L)

    @Test
    fun dedupesSameNumberWithDifferentDisplayFormatting() {
        // Stored numbers are canonical E.164; the same line on two phones differs
        // only in how it was typed (display), not in the normalized key.
        val existing = listOf(entry("blocked", "+15551234567", "(555) 123-4567"))
        val incoming = listOf(entry("blocked", "+15551234567", "555-123-4567"))

        val result = BackupMerge.merge(existing, incoming)

        assertTrue(result.added.isEmpty())
        assertEquals(1, result.skipped.size)
        assertEquals(1, result.merged.size)
    }

    @Test
    fun addsGenuinelyNewNumbers() {
        val existing = listOf(entry("blocked", "+15551234567"))
        val incoming = listOf(entry("blocked", "+15559998888"))

        val result = BackupMerge.merge(existing, incoming)

        assertEquals(1, result.added.size)
        assertEquals(2, result.merged.size)
    }

    @Test
    fun sameNumberOnDifferentListsAreKeptSeparate() {
        val existing = listOf(entry("blocked", "+15551234567"))
        val incoming = listOf(entry("allowed", "+15551234567"))

        val result = BackupMerge.merge(existing, incoming)

        assertEquals(1, result.added.size)
        assertEquals(2, result.merged.size)
    }

    @Test
    fun dedupesWithinIncomingBatch() {
        val incoming = listOf(
            entry("blocked", "+15551234567", "(555) 123-4567"),
            entry("blocked", "+15551234567", "555.123.4567"),
        )

        val result = BackupMerge.merge(existing = emptyList(), incoming = incoming)

        assertEquals(1, result.added.size)
        assertEquals(1, result.skipped.size)
    }

    @Test
    fun skipsEntriesThatNormalizeToNothing() {
        val incoming = listOf(entry("blocked", "", ""))

        val result = BackupMerge.merge(existing = emptyList(), incoming = incoming)

        assertTrue(result.added.isEmpty())
        assertEquals(1, result.skipped.size)
    }
}
