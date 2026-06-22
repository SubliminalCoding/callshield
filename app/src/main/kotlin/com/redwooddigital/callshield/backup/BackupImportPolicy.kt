package com.redwooddigital.callshield.backup

import com.redwooddigital.callshield.data.StoredNumberListType

/**
 * Pure import-write policy, extracted so backup import behavior is JVM-unit-testable.
 * No Android imports.
 */
object BackupImportPolicy {

    /**
     * The authoritative raw value to persist for an imported entry: the
     * normalized E.164 number, NOT the (possibly local-format or stale) display
     * text. Persisting from display let valid entries silently fail to save when
     * the repository re-validated the display string (callshield-kn7).
     */
    fun rawForUpsert(entry: BackupEntry): String =
        entry.normalizedNumber.ifBlank { entry.displayNumber }

    fun writeEntries(
        entries: List<BackupEntry>,
        writeEntry: (entry: BackupEntry, raw: String) -> Boolean,
    ): BackupImportWriteSummary {
        var successful = 0
        var failed = 0
        for (entry in entries) {
            if (!isSupportedListType(entry.listType)) {
                failed++
                continue
            }
            val raw = rawForUpsert(entry)
            if (writeEntry(entry, raw)) {
                successful++
            } else {
                failed++
            }
        }
        return BackupImportWriteSummary(successful = successful, failed = failed)
    }

    fun isSupportedListType(listType: String): Boolean =
        listType == StoredNumberListType.BLOCKED ||
            listType == StoredNumberListType.ALLOWED ||
            listType == StoredNumberListType.BLOCKED_PREFIX ||
            listType == StoredNumberListType.ALLOWED_PREFIX

    /**
     * Run the import [writes], then run [refreshRules] to completion, THEN return.
     * Callers must not report import success before screening rules reflect the
     * imported numbers, or a call right after import can be decided from the old
     * rule set (callshield-2np).
     */
    fun finalizeImport(
        writes: () -> BackupImportWriteSummary,
        refreshRules: () -> Boolean,
        rollback: () -> Unit = {},
    ): BackupImportWriteSummary {
        try {
            val result = writes()
            if (!refreshRules()) {
                throw IllegalStateException("Imported rules could not be loaded for screening.")
            }
            return result
        } catch (error: Throwable) {
            runCatching { rollback() }
            throw error
        }
    }
}

data class BackupImportWriteSummary(
    val successful: Int,
    val failed: Int,
)
