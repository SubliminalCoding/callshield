package com.redwooddigital.callshield.data

import com.redwooddigital.callshield.screening.BlockDecider

object StoredNumberInput {
    fun normalizedOrNull(rawNumber: String): String? {
        val normalized = BlockDecider.normalize(rawNumber)
        return normalized.ifEmpty { null }
    }
}
