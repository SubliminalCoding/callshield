package com.redwooddigital.callshield.screening

import java.time.LocalDateTime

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

    fun shouldBlock(
        rawNumber: String,
        callerVerificationStatus: CallerVerificationStatus = CallerVerificationStatus.UNKNOWN,
        autoBlockFailedVerification: Boolean = false,
        blockWithheldNumbers: Boolean = false,
        blockNeighborSpoofNumbers: Boolean = false,
        ownNumber: String = "",
        quietHoursSchedule: QuietHoursSchedule = QuietHoursSchedule(),
        currentTime: LocalDateTime? = null,
    ): Boolean =
        decide(
            rawNumber = rawNumber,
            callerVerificationStatus = callerVerificationStatus,
            autoBlockFailedVerification = autoBlockFailedVerification,
            blockWithheldNumbers = blockWithheldNumbers,
            blockNeighborSpoofNumbers = blockNeighborSpoofNumbers,
            ownNumber = ownNumber,
            quietHoursSchedule = quietHoursSchedule,
            currentTime = currentTime,
        ).shouldBlock

    fun decide(
        rawNumber: String,
        callerVerificationStatus: CallerVerificationStatus = CallerVerificationStatus.UNKNOWN,
        autoBlockFailedVerification: Boolean = false,
        blockWithheldNumbers: Boolean = false,
        blockNeighborSpoofNumbers: Boolean = false,
        ownNumber: String = "",
        quietHoursSchedule: QuietHoursSchedule = QuietHoursSchedule(),
        currentTime: LocalDateTime? = null,
    ): BlockDecision =
        decide(
            rawNumber = rawNumber,
            ruleSets = ruleSets,
            callerVerificationStatus = callerVerificationStatus,
            autoBlockFailedVerification = autoBlockFailedVerification,
            blockWithheldNumbers = blockWithheldNumbers,
            blockNeighborSpoofNumbers = blockNeighborSpoofNumbers,
            ownNumber = ownNumber,
            quietHoursSchedule = quietHoursSchedule,
            currentTime = currentTime,
        )

    fun decide(
        rawNumber: String,
        ruleSets: ScreeningRuleSets,
        callerVerificationStatus: CallerVerificationStatus = CallerVerificationStatus.UNKNOWN,
        autoBlockFailedVerification: Boolean = false,
        blockWithheldNumbers: Boolean = false,
        blockNeighborSpoofNumbers: Boolean = false,
        ownNumber: String = "",
        quietHoursSchedule: QuietHoursSchedule = QuietHoursSchedule(),
        currentTime: LocalDateTime? = null,
    ): BlockDecision {
        val currentRules = ruleSets.normalized()
        val normalized = normalize(rawNumber)

        // Explicit user choices always win, in this precedence:
        //   1. blocklist (specific number) -> always block. For a call blocker,
        //      adding a number to the blocklist is a deliberate "stop this caller"
        //      and must win, even over an existing allowlist entry (decided 2026-06-20).
        //   2. allowlist (specific number) -> always allow
        //   3. allow prefix -> allow (carve a trusted sub-range out of a blocked range)
        //   4. block prefix -> block
        if (normalized.isNotEmpty()) {
            if (currentRules.blockedNumbers.any { numbersMatch(it, rawNumber) }) {
                return BlockDecision.block(BlockRule.NUMBER_LIST, 100)
            }
            if (currentRules.allowedNumbers.any { numbersMatch(it, rawNumber) }) return BlockDecision.ALLOWLIST
            val incomingDigits = digitsOnly(rawNumber)
            if (currentRules.allowedPrefixes.any { incomingDigits.startsWith(digitsOnly(it)) }) {
                return BlockDecision.ALLOWLIST
            }
            if (currentRules.blockedPrefixes.any { incomingDigits.startsWith(digitsOnly(it)) }) {
                return BlockDecision.block(BlockRule.PREFIX, 80)
            }
        }

        if (currentTime != null && quietHoursSchedule.isActiveAt(currentTime)) {
            when (quietHoursSchedule.policy) {
                QuietHoursPolicy.BLOCK_UNKNOWN_CALLERS -> {
                    if (normalized.isEmpty() || currentRules.contactNumbers.none { numbersMatch(it, rawNumber) }) {
                        return BlockDecision.block(BlockRule.QUIET_HOURS, 55)
                    }
                }
                QuietHoursPolicy.BLOCK_EVERYONE_EXCEPT_ALLOWLIST ->
                    return BlockDecision.block(BlockRule.QUIET_HOURS, 55)
            }
        }

        if (normalized.isEmpty() && blockWithheldNumbers) {
            return BlockDecision.block(BlockRule.WITHHELD, 70)
        }

        if (
            blockNeighborSpoofNumbers &&
            isNeighborSpoof(normalized, normalize(ownNumber))
        ) {
            return BlockDecision.block(BlockRule.NEIGHBOR_SPOOF, 60)
        }

        if (
            autoBlockFailedVerification &&
            callerVerificationStatus == CallerVerificationStatus.FAILED
        ) {
            return BlockDecision.block(BlockRule.FAILED_VERIFICATION, 60)
        }

        // Contacts-only (allowlist) mode: allow ONLY known contacts (and the
        // allowlist, handled above). Unknown/withheld callers — whose number
        // normalizes to empty — are not contacts, so they are blocked.
        if (currentRules.contactsOnlyMode) {
            return if (normalized.isEmpty() || currentRules.contactNumbers.none { numbersMatch(it, rawNumber) }) {
                BlockDecision.block(BlockRule.CONTACTS_ONLY, 50)
            } else {
                BlockDecision.ALLOWED
            }
        }

        // Default mode: block only what is explicitly on the blocklist.
        return BlockDecision.ALLOWED
    }

    fun normalize(number: String): String =
        buildString {
            for (c in number) {
                if (c.isDigit() || c == '+') append(c)
            }
        }

    /** Digits only — drops '+', spaces, dashes, parens. */
    fun digitsOnly(number: String): String = number.filter { it.isDigit() }

    /**
     * National significant digits: drops a leading NANP country code "1" from an
     * 11-digit number so "+1 240 555 0199", "1-240-555-0199" and "(240) 555-0199"
     * all reduce to the same key.
     */
    private fun significantDigits(number: String): String {
        val d = digitsOnly(number)
        return if (d.length == 11 && d.startsWith("1")) d.substring(1) else d
    }

    /**
     * True if two phone numbers refer to the same line despite formatting and
     * country-code differences. Carriers deliver caller ID inconsistently
     * (sometimes "+1..." E.164, sometimes national "..." with no country code),
     * so exact-string matching silently fails to block. We compare on digits,
     * then on NANP significant digits, then fall back to a suffix match of the
     * national significant number (>= 7 digits) — the standard heuristic.
     */
    fun numbersMatch(storedNumber: String, incomingNumber: String): Boolean {
        val a = digitsOnly(storedNumber)
        val b = digitsOnly(incomingNumber)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        val sa = significantDigits(storedNumber)
        val sb = significantDigits(incomingNumber)
        if (sa.isNotEmpty() && sa == sb) return true
        val shorter = if (sa.length <= sb.length) sa else sb
        val longer = if (sa.length <= sb.length) sb else sa
        return shorter.length >= 7 && longer.endsWith(shorter)
    }

    /** Diagnostic snapshot of the loaded rules (for logcat debugging). */
    fun debugRuleSummary(includeRuleDetails: Boolean = false): String =
        debugRuleSummary(ruleSets, includeRuleDetails)

    fun debugRuleSummary(rules: ScreeningRuleSets, includeRuleDetails: Boolean = false): String {
        val r = rules.normalized()
        val counts = "blocked=${r.blockedNumbers.size} allowed=${r.allowedNumbers.size} " +
            "blockedPrefix=${r.blockedPrefixes.size} allowedPrefix=${r.allowedPrefixes.size} " +
            "contacts=${r.contactNumbers.size} contactsOnly=${r.contactsOnlyMode}"
        if (!includeRuleDetails) return counts
        return "$counts blockedRules=${r.blockedNumbers} allowedRules=${r.allowedNumbers} " +
            "blockedPrefixRules=${r.blockedPrefixes} allowedPrefixRules=${r.allowedPrefixes}"
    }

    private fun isNeighborSpoof(normalizedIncoming: String, normalizedOwnNumber: String): Boolean {
        val incomingNanp = nanpSubscriberDigits(normalizedIncoming) ?: return false
        val ownNanp = nanpSubscriberDigits(normalizedOwnNumber) ?: return false
        return incomingNanp != ownNanp && incomingNanp.take(6) == ownNanp.take(6)
    }

    private fun nanpSubscriberDigits(normalizedNumber: String): String? {
        val digits = normalizedNumber.filter { it.isDigit() }
        val subscriberDigits = if (digits.length == 11 && digits.startsWith("1")) {
            digits.drop(1)
        } else {
            digits
        }
        return subscriberDigits.takeIf { it.length == 10 }
    }
}

enum class CallerVerificationStatus {
    FAILED,
    PASSED,
    NOT_VERIFIED,
    UNKNOWN,
}

data class BlockDecision(
    val shouldBlock: Boolean,
    val rule: BlockRule,
    val score: Int,
) {
    companion object {
        val ALLOWED = BlockDecision(shouldBlock = false, rule = BlockRule.NONE, score = 0)
        val ALLOWLIST = BlockDecision(shouldBlock = false, rule = BlockRule.ALLOWLIST, score = 0)

        fun block(rule: BlockRule, score: Int): BlockDecision =
            BlockDecision(shouldBlock = true, rule = rule, score = score)
    }
}

enum class BlockRule(val logKey: String) {
    NONE("none"),
    ALLOWLIST("allowlist"),
    NUMBER_LIST("number_list"),
    PREFIX("prefix"),
    WITHHELD("withheld"),
    NEIGHBOR_SPOOF("neighbor_spoof"),
    FAILED_VERIFICATION("failed_verification"),
    QUIET_HOURS("quiet_hours"),
    CONTACTS_ONLY("contacts_only"),
}

data class ScreeningRuleSets(
    val blockedNumbers: Set<String>,
    val allowedNumbers: Set<String> = emptySet(),
    val blockedPrefixes: Set<String> = emptySet(),
    val allowedPrefixes: Set<String> = emptySet(),
    /**
     * When true, only numbers in [contactNumbers] (or the allowlist) are let
     * through; everything else — including withheld/unknown callers — is
     * blocked. Off by default, so the default behavior is unchanged.
     */
    val contactsOnlyMode: Boolean = false,
    /** Normalized numbers known from the user's contacts (Contact Scopes aware). */
    val contactNumbers: Set<String> = emptySet(),
) {
    fun normalized(): ScreeningRuleSets =
        ScreeningRuleSets(
            blockedNumbers = blockedNumbers.normalizeNumbers(),
            allowedNumbers = allowedNumbers.normalizeNumbers(),
            blockedPrefixes = blockedPrefixes.normalizeNumbers(),
            allowedPrefixes = allowedPrefixes.normalizeNumbers(),
            contactsOnlyMode = contactsOnlyMode,
            contactNumbers = contactNumbers.normalizeNumbers(),
        )

    companion object {
        val EMPTY = ScreeningRuleSets(blockedNumbers = emptySet())

        private fun Set<String>.normalizeNumbers(): Set<String> =
            mapNotNullTo(mutableSetOf()) { normalizedOrNull(it) }

        private fun normalizedOrNull(rawNumber: String): String? {
            val normalized = BlockDecider.normalize(rawNumber)
            return normalized.ifEmpty { null }
        }
    }
}
