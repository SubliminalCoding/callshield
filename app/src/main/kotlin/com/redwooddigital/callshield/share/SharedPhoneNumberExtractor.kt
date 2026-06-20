package com.redwooddigital.callshield.share

import com.redwooddigital.callshield.data.StoredNumberInput
import com.redwooddigital.callshield.screening.BlockDecider
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class SharedPhoneNumber(
    val displayNumber: String,
    val normalizedNumber: String,
)

object SharedPhoneNumberExtractor {
    private val candidatePattern = Regex("""(?i)(?:tel:)?\+?\(?[0-9][0-9().\-\t ]{6,}[0-9]""")

    fun extract(text: String?): SharedPhoneNumber? {
        if (text.isNullOrBlank()) return null
        val decoded = decode(text.trim())
        return candidatePattern.findAll(decoded)
            .mapNotNull { candidateToNumber(it.value) }
            .firstOrNull()
    }

    private fun candidateToNumber(candidate: String): SharedPhoneNumber? {
        val display = candidate
            .replace(Regex("(?i)^tel:"), "")
            .trim()
            .trimEnd('.', ',', ';', ':')
        val normalized = normalizedForSave(display) ?: return null
        return SharedPhoneNumber(displayNumber = display, normalizedNumber = normalized)
    }

    private fun normalizedForSave(raw: String): String? {
        StoredNumberInput.normalizedOrNull(raw)?.let { return it }

        val normalized = BlockDecider.normalize(raw)
        val digits = BlockDecider.digitsOnly(normalized)
        val withCountryCode = when {
            digits.length == 10 -> "+1$digits"
            digits.length == 11 && digits.startsWith("1") -> "+$digits"
            else -> null
        }
        return withCountryCode?.let(StoredNumberInput::normalizedOrNull)
    }

    private fun decode(raw: String): String =
        if (!raw.contains("%")) {
            raw
        } else {
        runCatching {
            URLDecoder.decode(raw.replace("+", "%2B"), StandardCharsets.UTF_8.name())
        }.getOrDefault(raw)
        }
}
