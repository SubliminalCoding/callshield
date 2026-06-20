package com.redwooddigital.callshield.share

import com.redwooddigital.callshield.data.StoredNumberEntry

internal data class ShareBlockPlan(
    val createdBlockedRule: Boolean,
) {
    companion object {
        fun forExistingEntry(existingEntry: StoredNumberEntry?): ShareBlockPlan =
            ShareBlockPlan(createdBlockedRule = existingEntry == null)
    }
}
