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
        blockInternationalCalls: Boolean = false,
        homeCountryCode: String = "",
        letRepeatCallersThrough: Boolean = false,
        isRepeatCall: Boolean = false,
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
            blockInternationalCalls = blockInternationalCalls,
            homeCountryCode = homeCountryCode,
            letRepeatCallersThrough = letRepeatCallersThrough,
            isRepeatCall = isRepeatCall,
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
        blockInternationalCalls: Boolean = false,
        homeCountryCode: String = "",
        letRepeatCallersThrough: Boolean = false,
        isRepeatCall: Boolean = false,
    ): BlockDecision {
        val currentRules = ruleSets.normalized()
        val normalized = normalize(rawNumber)

        // Explicit user choices always win, in this precedence:
        //   1. blocklist (specific number) -> always block. For a call blocker,
        //      adding a number to the blocklist is a deliberate "stop this caller"
        //      and must win, even over an existing allowlist entry (decided 2026-06-20).
        //   2. allowlist (specific number) -> always allow
        //   3. community blocklist -> block. Below the allowlist so "Allow" on a
        //      community-listed number actually lets it ring.
        //   4. allow prefix -> allow (carve a trusted sub-range out of a blocked range)
        //   5. block prefix -> block
        if (normalized.isNotEmpty()) {
            if (currentRules.blockedNumbers.any { numbersMatch(it, rawNumber) }) {
                return BlockDecision.block(BlockRule.NUMBER_LIST, 100)
            }
            if (currentRules.allowedNumbers.any { numbersMatch(it, rawNumber) }) return BlockDecision.ALLOWLIST
            if (currentRules.communityBlockedNumbers.any { numbersMatch(it, rawNumber) }) {
                return BlockDecision.block(BlockRule.NUMBER_LIST, 90)
            }
            val incomingDigits = digitsOnly(rawNumber)
            if (currentRules.allowedPrefixes.any { incomingDigits.startsWith(digitsOnly(it)) }) {
                return BlockDecision.ALLOWLIST
            }
            if (currentRules.blockedPrefixes.any { incomingDigits.startsWith(digitsOnly(it)) }) {
                return BlockDecision.block(BlockRule.PREFIX, 80)
            }
        }

        val heuristic = heuristicDecision(
            rawNumber = rawNumber,
            normalized = normalized,
            currentRules = currentRules,
            callerVerificationStatus = callerVerificationStatus,
            autoBlockFailedVerification = autoBlockFailedVerification,
            blockWithheldNumbers = blockWithheldNumbers,
            blockNeighborSpoofNumbers = blockNeighborSpoofNumbers,
            ownNumber = ownNumber,
            quietHoursSchedule = quietHoursSchedule,
            currentTime = currentTime,
            blockInternationalCalls = blockInternationalCalls,
            homeCountryCode = homeCountryCode,
        )

        // Repeat callers: a second call from the same number shortly after a
        // rule-based block rings through, so a real person (a doctor, a school,
        // an emergency) can reach you. Never overrides the explicit lists above,
        // and a hidden caller has no number to recognize.
        if (heuristic.shouldBlock && letRepeatCallersThrough && isRepeatCall && normalized.isNotEmpty()) {
            return BlockDecision.REPEAT_CALLER
        }
        return heuristic
    }

    /**
     * Rule-based (not list-based) blocking: schedules, spam heuristics and modes.
     * Only reached when no explicit list entry matched.
     */
    private fun heuristicDecision(
        rawNumber: String,
        normalized: String,
        currentRules: ScreeningRuleSets,
        callerVerificationStatus: CallerVerificationStatus,
        autoBlockFailedVerification: Boolean,
        blockWithheldNumbers: Boolean,
        blockNeighborSpoofNumbers: Boolean,
        ownNumber: String,
        quietHoursSchedule: QuietHoursSchedule,
        currentTime: LocalDateTime?,
        blockInternationalCalls: Boolean,
        homeCountryCode: String,
    ): BlockDecision {
        val isContact = normalized.isNotEmpty() && currentRules.contactNumbers.any { numbersMatch(it, rawNumber) }

        if (currentTime != null && quietHoursSchedule.isActiveAt(currentTime)) {
            when (quietHoursSchedule.policy) {
                QuietHoursPolicy.BLOCK_UNKNOWN_CALLERS -> {
                    if (!isContact) {
                        return BlockDecision.block(BlockRule.QUIET_HOURS, 55)
                    }
                }
                QuietHoursPolicy.BLOCK_EVERYONE_EXCEPT_ALLOWLIST ->
                    return BlockDecision.block(BlockRule.QUIET_HOURS, 55)
            }
        }

        // "Only ring calls from my country": saved contacts abroad still ring.
        if (blockInternationalCalls && !isContact && isInternational(rawNumber, homeCountryCode)) {
            return BlockDecision.block(BlockRule.INTERNATIONAL, 65)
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
            return if (!isContact) {
                BlockDecision.block(BlockRule.CONTACTS_ONLY, 50)
            } else {
                BlockDecision.ALLOWED
            }
        }

        // Default mode: block only what is explicitly on the blocklist.
        return BlockDecision.ALLOWED
    }

    /**
     * True when the caller is dialing from outside [homeCountryCode] (digits only,
     * e.g. "1" or "44"). Callers from home usually arrive in national format; a
     * foreign caller arrives as "+<code>..." or with an exit prefix ("011" in the
     * NANP, "00" almost everywhere else). Unknown home country -> never international,
     * so a missing setting can't block everyone.
     */
    fun isInternational(rawNumber: String, homeCountryCode: String): Boolean {
        val home = digitsOnly(homeCountryCode)
        if (home.isEmpty()) return false
        val trimmed = rawNumber.trim()
        val digits = digitsOnly(trimmed)
        if (digits.isEmpty()) return false
        val afterExit = when {
            trimmed.startsWith("+") -> digits
            home == "1" && digits.startsWith("011") -> digits.removePrefix("011")
            home != "1" && digits.startsWith("00") -> digits.removePrefix("00")
            else -> return false
        }
        return afterExit.isNotEmpty() && !afterExit.startsWith(home)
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
        val REPEAT_CALLER = BlockDecision(shouldBlock = false, rule = BlockRule.REPEAT_CALLER, score = 0)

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
    INTERNATIONAL("international"),
    REPEAT_CALLER("repeat_caller"),
    ;

    /** List-based rules the user set up deliberately; repeat calls never bypass these. */
    val isExplicitList: Boolean
        get() = this == NUMBER_LIST || this == PREFIX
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
    /** Opt-in imported community list. Ranks below the user's own allowlist. */
    val communityBlockedNumbers: Set<String> = emptySet(),
) {
    fun normalized(): ScreeningRuleSets =
        ScreeningRuleSets(
            blockedNumbers = blockedNumbers.normalizeNumbers(),
            allowedNumbers = allowedNumbers.normalizeNumbers(),
            blockedPrefixes = blockedPrefixes.normalizeNumbers(),
            allowedPrefixes = allowedPrefixes.normalizeNumbers(),
            contactsOnlyMode = contactsOnlyMode,
            contactNumbers = contactNumbers.normalizeNumbers(),
            communityBlockedNumbers = communityBlockedNumbers.normalizeNumbers(),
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
