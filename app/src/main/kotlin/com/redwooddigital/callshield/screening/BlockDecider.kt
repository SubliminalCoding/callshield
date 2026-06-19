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

    fun shouldBlock(
        rawNumber: String,
        callerVerificationStatus: CallerVerificationStatus = CallerVerificationStatus.UNKNOWN,
        autoBlockFailedVerification: Boolean = false,
        blockWithheldNumbers: Boolean = false,
        blockNeighborSpoofNumbers: Boolean = false,
        ownNumber: String = "",
    ): Boolean =
        decide(
            rawNumber = rawNumber,
            callerVerificationStatus = callerVerificationStatus,
            autoBlockFailedVerification = autoBlockFailedVerification,
            blockWithheldNumbers = blockWithheldNumbers,
            blockNeighborSpoofNumbers = blockNeighborSpoofNumbers,
            ownNumber = ownNumber,
        ).shouldBlock

    fun decide(
        rawNumber: String,
        callerVerificationStatus: CallerVerificationStatus = CallerVerificationStatus.UNKNOWN,
        autoBlockFailedVerification: Boolean = false,
        blockWithheldNumbers: Boolean = false,
        blockNeighborSpoofNumbers: Boolean = false,
        ownNumber: String = "",
    ): BlockDecision {
        val currentRules = ruleSets
        val normalized = normalize(rawNumber)

        // Explicit user choices always win, in this precedence:
        //   1. allowlist  -> always allow
        //   2. blocklist  -> always block (even if the number is a contact)
        if (normalized.isNotEmpty()) {
            if (normalized in currentRules.allowedNumbers) return BlockDecision.ALLOWLIST
            if (normalized in currentRules.blockedNumbers) return BlockDecision.block(BlockRule.NUMBER_LIST, 100)
            if (currentRules.allowedPrefixes.any { normalized.startsWith(it) }) return BlockDecision.ALLOWLIST
            if (currentRules.blockedPrefixes.any { normalized.startsWith(it) }) {
                return BlockDecision.block(BlockRule.PREFIX, 80)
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
            return if (normalized.isEmpty() || normalized !in currentRules.contactNumbers) {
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
