package com.redwooddigital.callshield.data

import com.redwooddigital.callshield.screening.ScreeningRuleSets

class StoredNumberRepository(
    private val dao: StoredNumberDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun currentRuleSets(): ScreeningRuleSets {
        val entries = dao.allEntries()
        return ScreeningRuleSets(
            blockedNumbers = entries.normalizedNumbersFor(StoredNumberListType.BLOCKED),
            allowedNumbers = entries.normalizedNumbersFor(StoredNumberListType.ALLOWED),
            blockedPrefixes = entries.normalizedNumbersFor(StoredNumberListType.BLOCKED_PREFIX),
            allowedPrefixes = entries.normalizedNumbersFor(StoredNumberListType.ALLOWED_PREFIX),
        ).normalized()
    }

    fun blockedEntries(): List<StoredNumberEntry> =
        dao.entriesForList(StoredNumberListType.BLOCKED)

    fun allowedEntries(): List<StoredNumberEntry> =
        dao.entriesForList(StoredNumberListType.ALLOWED)

    fun blockedPrefixEntries(): List<StoredNumberEntry> =
        dao.entriesForList(StoredNumberListType.BLOCKED_PREFIX)

    fun allowedPrefixEntries(): List<StoredNumberEntry> =
        dao.entriesForList(StoredNumberListType.ALLOWED_PREFIX)

    fun upsertBlockedNumber(rawNumber: String, label: String? = null): Boolean =
        upsert(rawNumber, StoredNumberListType.BLOCKED, label)

    fun upsertAllowedNumber(rawNumber: String, label: String? = null): Boolean =
        upsert(rawNumber, StoredNumberListType.ALLOWED, label)

    fun upsertBlockedPrefix(rawPrefix: String): Boolean =
        upsertPrefix(rawPrefix, StoredNumberListType.BLOCKED_PREFIX)

    fun upsertAllowedPrefix(rawPrefix: String): Boolean =
        upsertPrefix(rawPrefix, StoredNumberListType.ALLOWED_PREFIX)

    fun deleteBlockedNumber(rawNumber: String) {
        delete(rawNumber, StoredNumberListType.BLOCKED)
    }

    fun deleteBlockedEntry(entry: StoredNumberEntry) {
        dao.deleteByNumber(StoredNumberListType.BLOCKED, entry.normalizedNumber)
    }

    fun deleteAllowedEntry(entry: StoredNumberEntry) {
        dao.deleteByNumber(StoredNumberListType.ALLOWED, entry.normalizedNumber)
    }

    fun restoreBlockedEntry(entry: StoredNumberEntry): Boolean {
        val normalized = normalizedOrNull(entry.normalizedNumber) ?: return false
        dao.upsert(
            entry.copy(
                listType = StoredNumberListType.BLOCKED,
                normalizedNumber = normalized,
            )
        )
        return true
    }

    fun replaceBlockedEntry(entry: StoredNumberEntry, rawNumber: String, label: String? = null): Boolean {
        val normalized = normalizedOrNull(rawNumber) ?: return false
        dao.deleteByNumber(StoredNumberListType.BLOCKED, entry.normalizedNumber)
        dao.upsert(
            StoredNumberEntry(
                listType = StoredNumberListType.BLOCKED,
                normalizedNumber = normalized,
                displayNumber = rawNumber,
                createdAtEpochMillis = clock(),
                label = label?.trim()?.takeIf(String::isNotEmpty),
            )
        )
        return true
    }

    fun replaceAllowedEntry(entry: StoredNumberEntry, rawNumber: String, label: String? = null): Boolean {
        val normalized = normalizedOrNull(rawNumber) ?: return false
        dao.deleteByNumber(StoredNumberListType.ALLOWED, entry.normalizedNumber)
        dao.upsert(
            StoredNumberEntry(
                listType = StoredNumberListType.ALLOWED,
                normalizedNumber = normalized,
                displayNumber = rawNumber,
                createdAtEpochMillis = clock(),
                label = label?.trim()?.takeIf(String::isNotEmpty),
            )
        )
        return true
    }

    fun replacePrefixEntry(entry: StoredNumberEntry, rawPrefix: String): Boolean {
        val normalized = StoredNumberInput.prefixOrNull(rawPrefix) ?: return false
        if (entry.listType != StoredNumberListType.BLOCKED_PREFIX &&
            entry.listType != StoredNumberListType.ALLOWED_PREFIX
        ) {
            return false
        }
        dao.deleteByNumber(entry.listType, entry.normalizedNumber)
        dao.upsert(
            StoredNumberEntry(
                listType = entry.listType,
                normalizedNumber = normalized,
                displayNumber = rawPrefix,
                createdAtEpochMillis = clock(),
            )
        )
        return true
    }

    fun deleteAllowedNumber(rawNumber: String) {
        delete(rawNumber, StoredNumberListType.ALLOWED)
    }

    fun deleteBlockedPrefix(rawPrefix: String) {
        deletePrefix(rawPrefix, StoredNumberListType.BLOCKED_PREFIX)
    }

    fun deleteAllowedPrefix(rawPrefix: String) {
        deletePrefix(rawPrefix, StoredNumberListType.ALLOWED_PREFIX)
    }

    private fun upsert(rawNumber: String, listType: String, label: String? = null): Boolean {
        val normalized = normalizedOrNull(rawNumber) ?: return false
        dao.upsert(
            StoredNumberEntry(
                listType = listType,
                normalizedNumber = normalized,
                displayNumber = rawNumber,
                createdAtEpochMillis = clock(),
                label = label?.trim()?.takeIf(String::isNotEmpty),
            )
        )
        return true
    }

    private fun upsertPrefix(rawPrefix: String, listType: String): Boolean {
        val normalized = StoredNumberInput.prefixOrNull(rawPrefix) ?: return false
        dao.upsert(
            StoredNumberEntry(
                listType = listType,
                normalizedNumber = normalized,
                displayNumber = rawPrefix,
                createdAtEpochMillis = clock(),
            )
        )
        return true
    }

    private fun delete(rawNumber: String, listType: String) {
        val normalized = normalizedOrNull(rawNumber) ?: return
        dao.deleteByNumber(listType, normalized)
    }

    private fun deletePrefix(rawPrefix: String, listType: String) {
        val normalized = StoredNumberInput.prefixOrNull(rawPrefix) ?: return
        dao.deleteByNumber(listType, normalized)
    }

    private fun normalizedOrNull(rawNumber: String): String? =
        StoredNumberInput.normalizedOrNull(rawNumber)

    private fun List<StoredNumberEntry>.normalizedNumbersFor(listType: String): Set<String> =
        filter { it.listType == listType }
            .map { it.normalizedNumber }
            .toSet()
}
