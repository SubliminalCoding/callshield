package com.redwooddigital.callshield.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedPhoneNumberExtractorTest {
    @Test
    fun extractsFormattedUsNumberFromSharedText() {
        val number = SharedPhoneNumberExtractor.extract("Block this caller: (555) 123-4567")

        assertEquals("(555) 123-4567", number?.displayNumber)
        assertEquals("+15551234567", number?.normalizedNumber)
    }

    @Test
    fun extractsInternationalNumberWithLeadingPlus() {
        val number = SharedPhoneNumberExtractor.extract("Spam: +44 20 7946 0958")

        assertEquals("+442079460958", number?.normalizedNumber)
    }

    @Test
    fun keepsInternationalPlusWhenSharedTextContainsPercentEscape() {
        val number = SharedPhoneNumberExtractor.extract("Spam: +44 20 7946 0958 seen on site%2Fpage")

        assertEquals("+442079460958", number?.normalizedNumber)
    }

    @Test
    fun extractsPhoneNumberOnNextLineAfterSeparateDigitToken() {
        val number = SharedPhoneNumberExtractor.extract("Order 12345\n555-123-4567")

        assertEquals("555-123-4567", number?.displayNumber)
        assertEquals("+15551234567", number?.normalizedNumber)
    }

    @Test
    fun extractsTelUriAndDecodesEscapedPlus() {
        val number = SharedPhoneNumberExtractor.extract("tel:%2B15551234567")

        assertEquals("+15551234567", number?.displayNumber)
        assertEquals("+15551234567", number?.normalizedNumber)
    }

    @Test
    fun picksFirstValidPhoneNumberFromMessyText() {
        val number = SharedPhoneNumberExtractor.extract("Invoice 12345. Caller 1-555-222-3333, backup +15559990000")

        assertEquals("1-555-222-3333", number?.displayNumber)
        assertEquals("+15552223333", number?.normalizedNumber)
    }

    @Test
    fun returnsNullWhenNoValidNumberExists() {
        assertNull(SharedPhoneNumberExtractor.extract("No phone number here: ticket 12345"))
    }
}
