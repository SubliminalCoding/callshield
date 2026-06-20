package com.redwooddigital.callshield.data

import com.redwooddigital.callshield.screening.BlockDecider

object StoredNumberInput {
    private val e164Pattern = Regex("^\\+[1-9][0-9]{1,14}$")
    private val prefixPattern = Regex("^\\+[1-9][0-9]{0,14}$")

    fun normalizedOrNull(rawNumber: String): String? {
        val normalized = BlockDecider.normalize(rawNumber)
        return normalized.takeIf { e164Pattern.matches(it) }
    }

    fun prefixOrNull(rawPrefix: String): String? {
        val normalized = BlockDecider.normalize(rawPrefix)
        return normalized.takeIf { prefixPattern.matches(it) }
    }
}
