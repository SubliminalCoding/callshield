package com.redwooddigital.callshield.ui

import com.redwooddigital.callshield.data.ScreenedCallLogEntry
import com.redwooddigital.callshield.data.StoredNumberInput

object ScreenedCallLogNumber {
    fun savableValue(entry: ScreenedCallLogEntry): String? =
        savableCandidate(entry.normalizedNumber)
            ?: savableCandidate(entry.rawNumber)

    private fun savableCandidate(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        StoredNumberInput.normalizedOrNull(raw)?.let { return it }
        val submitted = PhoneNumberEntryFormatter.valueForSubmit(raw)
        return StoredNumberInput.normalizedOrNull(submitted)
    }
}
