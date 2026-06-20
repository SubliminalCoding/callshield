package com.redwooddigital.callshield.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneNumberEntryFormatterTest {
    @Test
    fun formatsTenDigitUsNumbersWhileTyping() {
        assertEquals("(555) 123-4567", PhoneNumberEntryFormatter.formatForEditing("5551234567"))
    }

    @Test
    fun submitsTenDigitUsNumbersWithCountryCode() {
        assertEquals("+15551234567", PhoneNumberEntryFormatter.valueForSubmit("(555) 123-4567"))
    }

    @Test
    fun submitsElevenDigitUsNumbersWithCountryCode() {
        assertEquals("+15551234567", PhoneNumberEntryFormatter.valueForSubmit("1 555 123 4567"))
    }

    @Test
    fun keepsExplicitInternationalCountryCode() {
        assertEquals("+442079460958", PhoneNumberEntryFormatter.valueForSubmit("+44 20 7946 0958"))
    }
}
