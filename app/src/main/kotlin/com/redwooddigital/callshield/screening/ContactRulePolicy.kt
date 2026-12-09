package com.redwooddigital.callshield.screening

/**
 * Whether any enabled rule needs to know who is in the user's contacts. We only
 * touch the contacts provider when one does.
 */
object ContactRulePolicy {
    fun needsContacts(contactsOnlyMode: Boolean, settings: CallHandlingSettings): Boolean =
        contactsOnlyMode ||
            settings.quietHoursSchedule.blocksNonContacts ||
            settings.blockInternationalCalls
}
