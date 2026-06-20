package com.redwooddigital.callshield.share

import com.redwooddigital.callshield.data.StoredNumberEntry
import com.redwooddigital.callshield.data.StoredNumberListType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareBlockPlanTest {
    @Test
    fun existingBlockedEntryWasNotCreatedByShareAction() {
        val existing = StoredNumberEntry(
            listType = StoredNumberListType.BLOCKED,
            normalizedNumber = "+15551234567",
            displayNumber = "(555) 123-4567",
            createdAtEpochMillis = 123L,
            label = "known scam",
        )

        val plan = ShareBlockPlan.forExistingEntry(existing)

        assertFalse(plan.createdBlockedRule)
    }

    @Test
    fun missingBlockedEntryWasCreatedByShareAction() {
        val plan = ShareBlockPlan.forExistingEntry(null)

        assertTrue(plan.createdBlockedRule)
    }
}
