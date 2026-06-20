package com.redwooddigital.callshield.backup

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

    /**
     * Run the import [writes], then run [refreshRules] to completion, THEN return.
     * Callers must not report import success before screening rules reflect the
     * imported numbers, or a call right after import can be decided from the old
     * rule set (callshield-2np).
     */
    fun <R> finalizeImport(writes: () -> R, refreshRules: () -> Unit): R {
        val result = writes()
        refreshRules()
        return result
    }
}
