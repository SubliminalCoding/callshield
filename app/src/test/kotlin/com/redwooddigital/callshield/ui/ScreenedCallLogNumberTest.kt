package com.redwooddigital.callshield.ui

import com.redwooddigital.callshield.data.ScreenedCallLogEntry
import com.redwooddigital.callshield.screening.BlockRule
import com.redwooddigital.callshield.screening.ScreenedCallLogPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenedCallLogNumberTest {

    @Test
    fun savableValueFallsBackToRawLocalNumberWhenNormalizedIsNotSavable() {
        val entry = entry(rawNumber = "5551234567", normalizedNumber = "5551234567")

        assertEquals("+15551234567", ScreenedCallLogNumber.savableValue(entry))
    }

    @Test
    fun savableValuePrefersE164NormalizedNumber() {
        val entry = entry(rawNumber = "555-123-4567", normalizedNumber = "+15551234567")

        assertEquals("+15551234567", ScreenedCallLogNumber.savableValue(entry))
    }

    @Test
    fun savableValueRejectsMissingNumber() {
        val entry = entry(rawNumber = null, normalizedNumber = null)

        assertNull(ScreenedCallLogNumber.savableValue(entry))
    }

    private fun entry(rawNumber: String?, normalizedNumber: String?) = ScreenedCallLogEntry(
        rawNumber = rawNumber,
        normalizedNumber = normalizedNumber,
        screenedAtEpochMillis = 0L,
        decision = ScreenedCallLogPolicy.DECISION_REJECTED,
        rule = BlockRule.NUMBER_LIST.logKey,
        skipCallLog = false,
    )
}
