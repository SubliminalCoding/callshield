package com.redwooddigital.callshield.screening

/**
 * Pure block/allow decision engine — NO Android dependencies, so it is fully
 * unit-testable on the JVM. This is the green-baseline seam the swarm grows:
 *
 *  - Phase 1: persistent blocklist/allowlist repository feeds [blockedNumbers].
 *  - Phase 2: spam heuristics (STIR/SHAKEN verstat, withheld/neighbor-spoof,
 *    opt-in offline community lists) plug in as additional rules here.
 *
 * Number matching is normalized (digits + leading '+') so formatting differences
 * never cause a miss.
 */
object BlockDecider {

    /** Replaced at runtime by the persistent repository (see beads). */
    @Volatile
    private var ruleSets: ScreeningRuleSets = ScreeningRuleSets.EMPTY

    fun replaceRuleSets(newRuleSets: ScreeningRuleSets) {
        ruleSets = newRuleSets.normalized()
    }

    fun shouldBlock(rawNumber: String): Boolean {
        val normalized = normalize(rawNumber)
        if (normalized.isEmpty()) return false
        val currentRules = ruleSets
        if (normalized in currentRules.allowedNumbers) return false
        return normalized in currentRules.blockedNumbers
    }

    fun normalize(number: String): String =
        buildString {
            for (c in number) {
                if (c.isDigit() || c == '+') append(c)
            }
        }
}

data class ScreeningRuleSets(
    val blockedNumbers: Set<String>,
    val allowedNumbers: Set<String> = emptySet(),
) {
    fun normalized(): ScreeningRuleSets =
        ScreeningRuleSets(
            blockedNumbers = blockedNumbers.mapNotNullTo(mutableSetOf()) { normalizedOrNull(it) },
            allowedNumbers = allowedNumbers.mapNotNullTo(mutableSetOf()) { normalizedOrNull(it) },
        )

    companion object {
        val EMPTY = ScreeningRuleSets(blockedNumbers = emptySet(), allowedNumbers = emptySet())

        private fun normalizedOrNull(rawNumber: String): String? {
            val normalized = BlockDecider.normalize(rawNumber)
            return normalized.ifEmpty { null }
        }
    }
}
