package com.redwooddigital.callshield.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StoredNumberInputTest {
    @Test
    fun normalizedOrNullKeepsDigitsAndLeadingPlus() {
        assertEquals("+15551234567", StoredNumberInput.normalizedOrNull("+1 (555) 123-4567"))
    }

    @Test
    fun normalizedOrNullRejectsBlankInput() {
        assertNull(StoredNumberInput.normalizedOrNull("   "))
    }
}
