package com.redwooddigital.callshield.data

import com.redwooddigital.callshield.screening.ScreeningRuleSets

class StoredNumberRepository(
    private val dao: StoredNumberDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun currentRuleSets(): ScreeningRuleSets =
        ScreeningRuleSets(
            blockedNumbers = dao.normalizedNumbersForList(StoredNumberListType.BLOCKED).toSet(),
            allowedNumbers = dao.normalizedNumbersForList(StoredNumberListType.ALLOWED).toSet(),
        ).normalized()

    fun blockedEntries(): List<StoredNumberEntry> =
        dao.entriesForList(StoredNumberListType.BLOCKED)

    fun allowedEntries(): List<StoredNumberEntry> =
        dao.entriesForList(StoredNumberListType.ALLOWED)

    fun upsertBlockedNumber(rawNumber: String): Boolean =
        upsert(rawNumber, StoredNumberListType.BLOCKED)

    fun upsertAllowedNumber(rawNumber: String): Boolean =
        upsert(rawNumber, StoredNumberListType.ALLOWED)

    fun deleteBlockedNumber(rawNumber: String) {
        delete(rawNumber, StoredNumberListType.BLOCKED)
    }

    fun deleteBlockedEntry(entry: StoredNumberEntry) {
        dao.deleteByNumber(StoredNumberListType.BLOCKED, entry.normalizedNumber)
    }

    fun deleteAllowedNumber(rawNumber: String) {
        delete(rawNumber, StoredNumberListType.ALLOWED)
    }

    private fun upsert(rawNumber: String, listType: String): Boolean {
        val normalized = normalizedOrNull(rawNumber) ?: return false
        dao.upsert(
            StoredNumberEntry(
                listType = listType,
                normalizedNumber = normalized,
                displayNumber = rawNumber,
                createdAtEpochMillis = clock(),
            )
        )
        return true
    }

    private fun delete(rawNumber: String, listType: String) {
        val normalized = normalizedOrNull(rawNumber) ?: return
        dao.deleteByNumber(listType, normalized)
    }

    private fun normalizedOrNull(rawNumber: String): String? =
        StoredNumberInput.normalizedOrNull(rawNumber)
}
