package com.redwooddigital.callshield.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoredNumberRepositoryTest {
    private val dao = FakeStoredNumberDao()
    private val repository = StoredNumberRepository(dao, clock = { 123L })

    @Test
    fun upsertBlockedNumberStoresNormalizedNumber() {
        assertTrue(repository.upsertBlockedNumber("+1 (555) 123-4567"))

        assertEquals(setOf("+15551234567"), repository.currentRuleSets().blockedNumbers)
        assertEquals(emptySet<String>(), repository.currentRuleSets().allowedNumbers)
    }

    @Test
    fun upsertAllowedNumberStoresSeparateAllowlistEntry() {
        assertTrue(repository.upsertAllowedNumber("+1 (555) 123-4567"))

        assertEquals(emptySet<String>(), repository.currentRuleSets().blockedNumbers)
        assertEquals(setOf("+15551234567"), repository.currentRuleSets().allowedNumbers)
    }

    @Test
    fun upsertBlockedNumberStoresTrimmedLabel() {
        assertTrue(repository.upsertBlockedNumber("+1 (555) 123-4567", label = " scam warranty "))

        val entry = repository.blockedEntries().single()
        assertEquals("scam warranty", entry.label)
    }

    @Test
    fun upsertBlockedNumberClearsBlankLabel() {
        assertTrue(repository.upsertBlockedNumber("+1 (555) 123-4567", label = " "))

        val entry = repository.blockedEntries().single()
        assertEquals(null, entry.label)
    }

    @Test
    fun upsertPrefixesStoresSeparateRuleSets() {
        assertTrue(repository.upsertBlockedPrefix("+44"))
        assertTrue(repository.upsertAllowedPrefix("+4420"))

        assertEquals(setOf("+44"), repository.currentRuleSets().blockedPrefixes)
        assertEquals(setOf("+4420"), repository.currentRuleSets().allowedPrefixes)
    }

    @Test
    fun upsertPrefixAcceptsOneDigitCountryCode() {
        assertTrue(repository.upsertBlockedPrefix("+1"))

        assertEquals(setOf("+1"), repository.currentRuleSets().blockedPrefixes)
    }

    @Test
    fun rejectsBlankOrUnparseableNumbers() {
        assertFalse(repository.upsertBlockedNumber(" --- "))

        assertEquals(emptySet<String>(), repository.currentRuleSets().blockedNumbers)
    }

    @Test
    fun deleteUsesNormalizedForm() {
        repository.upsertBlockedNumber("+1 (555) 123-4567")

        repository.deleteBlockedNumber("+15551234567")

        assertEquals(emptySet<String>(), repository.currentRuleSets().blockedNumbers)
    }

    @Test
    fun replaceBlockedEntryRejectsInvalidNumberWithoutDeletingExistingEntry() {
        repository.upsertBlockedNumber("+1 (555) 123-4567", label = "old block")
        val existing = repository.blockedEntries().single()

        assertFalse(repository.replaceBlockedEntry(existing, " --- ", label = "bad edit"))

        val entries = repository.blockedEntries()
        assertEquals(1, entries.size)
        assertEquals("+15551234567", entries.single().normalizedNumber)
        assertEquals("old block", entries.single().label)
    }

    @Test
    fun replaceAllowedEntryUpdatesAllowedNumberAndLabel() {
        repository.upsertAllowedNumber("+1 (555) 123-4567", label = "old")
        val existing = repository.allowedEntries().single()

        assertTrue(repository.replaceAllowedEntry(existing, "+1 (555) 987-6543", label = " trusted "))

        val entries = repository.allowedEntries()
        assertEquals(1, entries.size)
        assertEquals("+15559876543", entries.single().normalizedNumber)
        assertEquals("trusted", entries.single().label)
    }

    @Test
    fun replaceAllowedEntryRejectsInvalidNumberWithoutDeletingExistingEntry() {
        repository.upsertAllowedNumber("+1 (555) 123-4567", label = "old allow")
        val existing = repository.allowedEntries().single()

        assertFalse(repository.replaceAllowedEntry(existing, " --- ", label = "bad edit"))

        val entries = repository.allowedEntries()
        assertEquals(1, entries.size)
        assertEquals("+15551234567", entries.single().normalizedNumber)
        assertEquals("old allow", entries.single().label)
    }

    @Test
    fun replacePrefixEntryUpdatesPrefixInSameList() {
        repository.upsertBlockedPrefix("+44")
        val existing = repository.blockedPrefixEntries().single()

        assertTrue(repository.replacePrefixEntry(existing, "+1"))

        assertEquals(setOf("+1"), repository.currentRuleSets().blockedPrefixes)
        assertEquals(emptySet<String>(), repository.currentRuleSets().allowedPrefixes)
    }

    @Test
    fun replacePrefixEntryRejectsInvalidPrefixWithoutDeletingExistingEntry() {
        repository.upsertAllowedPrefix("+44")
        val existing = repository.allowedPrefixEntries().single()

        assertFalse(repository.replacePrefixEntry(existing, " --- "))

        assertEquals(setOf("+44"), repository.currentRuleSets().allowedPrefixes)
    }

    @Test
    fun restoreBlockedEntryPreservesLabel() {
        val removed = StoredNumberEntry(
            listType = StoredNumberListType.BLOCKED,
            normalizedNumber = "+15551234567",
            displayNumber = "(555) 123-4567",
            createdAtEpochMillis = 456L,
            label = "known scam",
        )

        assertTrue(repository.restoreBlockedEntry(removed))

        val restored = repository.blockedEntries().single()
        assertEquals("+15551234567", restored.normalizedNumber)
        assertEquals("known scam", restored.label)
    }

    @Test
    fun currentRuleSetsUsesOneSnapshotWhenRulesChangeDuringRead() {
        repository.upsertAllowedNumber("+1 (555) 123-4567")
        dao.afterFirstNormalizedRead = {
            dao.deleteByNumber(StoredNumberListType.ALLOWED, "+15551234567")
            dao.upsert(
                StoredNumberEntry(
                    listType = StoredNumberListType.BLOCKED,
                    normalizedNumber = "+15551234567",
                    displayNumber = "+15551234567",
                    createdAtEpochMillis = 456L,
                )
            )
        }

        val ruleSets = repository.currentRuleSets()

        assertEquals(emptySet<String>(), ruleSets.blockedNumbers)
        assertEquals(setOf("+15551234567"), ruleSets.allowedNumbers)
    }

    private class FakeStoredNumberDao : StoredNumberDao {
        private val entries = mutableMapOf<Pair<String, String>, StoredNumberEntry>()
        var afterFirstNormalizedRead: (() -> Unit)? = null

        override fun allEntries(): List<StoredNumberEntry> =
            entries.values.sortedWith(compareBy<StoredNumberEntry> { it.listType }.thenBy { it.normalizedNumber })

        override fun entriesForList(listType: String): List<StoredNumberEntry> =
            entries.values
                .filter { it.listType == listType }
                .sortedBy { it.normalizedNumber }

        override fun normalizedNumbersForList(listType: String): List<String> {
            val numbers = entriesForList(listType).map { it.normalizedNumber }
            afterFirstNormalizedRead?.let { callback ->
                afterFirstNormalizedRead = null
                callback()
            }
            return numbers
        }

        override fun upsert(entry: StoredNumberEntry) {
            entries[entry.listType to entry.normalizedNumber] = entry
        }

        override fun delete(entry: StoredNumberEntry) {
            entries.remove(entry.listType to entry.normalizedNumber)
        }

        override fun deleteByNumber(listType: String, normalizedNumber: String) {
            entries.remove(listType to normalizedNumber)
        }
    }
}
