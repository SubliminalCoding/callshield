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

    @Test
    fun normalizedOrNullRejectsNumbersWithoutLeadingPlus() {
        assertNull(StoredNumberInput.normalizedOrNull("1 (555) 123-4567"))
    }

    @Test
    fun normalizedOrNullRejectsZeroCountryCode() {
        assertNull(StoredNumberInput.normalizedOrNull("+05551234567"))
    }

    @Test
    fun normalizedOrNullRejectsNumbersLongerThanE164() {
        assertNull(StoredNumberInput.normalizedOrNull("+1234567890123456"))
    }

    @Test
    fun normalizedOrNullRejectsOneDigitCountryCode() {
        assertNull(StoredNumberInput.normalizedOrNull("+1"))
    }

    @Test
    fun prefixOrNullAcceptsOneDigitCountryCode() {
        assertEquals("+1", StoredNumberInput.prefixOrNull("+1"))
    }
}
