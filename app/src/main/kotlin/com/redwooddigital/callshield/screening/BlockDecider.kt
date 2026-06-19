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
    var blockedNumbers: Set<String> = emptySet()

    fun shouldBlock(rawNumber: String): Boolean {
        val normalized = normalize(rawNumber)
        if (normalized.isEmpty()) return false
        return blockedNumbers.any { normalize(it) == normalized }
    }

    fun normalize(number: String): String =
        buildString {
            for (c in number) {
                if (c.isDigit() || c == '+') append(c)
            }
        }
}
