package com.redwooddigital.callshield.screening

/** Content of a blocked-call alert notification. */
data class BlockedCallAlert(
    val title: String,
    val body: String,
)

/**
 * Pure decision for whether (and what) to alert when CallShield blocks a call.
 * Zero Android imports so it stays JVM-unit-testable — the Android shell
 * ([BlockedCallNotifier]) only posts whatever this returns.
 *
 * Product intent: a blocked caller can still reach carrier voicemail (we can't
 * touch the voicemail box without the default-dialer role). So instead of
 * silently swallowing the call, we tell the user it was blocked and to ignore
 * any voicemail from that number.
 */
object BlockedCallAlertPolicy {
    const val TITLE = "Blocked call"

    /**
     * @return the alert to post, or null when nothing should be shown.
     *
     * Fires ONLY on block decisions (reject or silence), only when alerts are
     * enabled, and never when the user chose to suppress the block notification
     * ([ScreeningResponseFlags.skipNotification]).
     */
    fun alertFor(
        rawNumber: String?,
        flags: ScreeningResponseFlags,
        rule: BlockRule,
        alertsEnabled: Boolean,
        repeatCallersCanRetry: Boolean = false,
    ): BlockedCallAlert? {
        if (!alertsEnabled) return null

        val blocked = flags.rejectCall || flags.silenceCall
        if (!blocked) return null

        // Honor the user's choice to keep blocked calls silent end-to-end.
        if (flags.skipNotification) return null

        val who = rawNumber?.trim()?.takeIf { it.isNotEmpty() } ?: "This caller"
        val reason = when (rule) {
            BlockRule.NUMBER_LIST -> "$who is on your blocklist."
            BlockRule.INTERNATIONAL -> "$who is calling from outside your country."
            BlockRule.CONTACTS_ONLY -> "$who isn't in your contacts."
            BlockRule.QUIET_HOURS -> "$who called during your quiet hours."
            else -> "$who was blocked by your spam rules."
        }
        val retryHint = if (repeatCallersCanRetry && !rule.isExplicitList && rawNumber?.isNotBlank() == true) {
            " If they call again within ${RepeatCallerPolicy.WINDOW_MINUTES} minutes, it will ring."
        } else {
            ""
        }
        return BlockedCallAlert(
            title = TITLE,
            body = "$reason Ignore any voicemail from them.$retryHint",
        )
    }
}
