package com.redwooddigital.callshield.data

import com.redwooddigital.callshield.screening.BlockDecider

/**
 * Parses a user-provided community blocklist file into normalized phone numbers.
 *
 * Pure (no Android, no I/O) so it stays JVM-unit-testable. Tolerant of the
 * common formats a shared blocklist arrives in: one entry per line, an optional
 * "number,label" CSV second column, '#' comments, and blank lines. Anything
 * that does not normalize to a number is dropped rather than erroring, so a
 * malformed line never breaks an import.
 */
object CommunityBlocklistParser {

    fun parse(rawText: String): Set<String> =
        rawText.lineSequence()
            .map { it.substringBefore('#') }        // strip whole-line and trailing comments
            .map { it.substringBefore(',').trim() } // keep the first column if CSV
            .map { BlockDecider.normalize(it) }
            .filter { BlockDecider.digitsOnly(it).isNotEmpty() }
            .toSet()
}
