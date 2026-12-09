package com.redwooddigital.callshield.screening

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CountryCallingCodesTest {

    @Test
    fun knownCountries() {
        assertEquals("1", CountryCallingCodes.forIso("us"))
        assertEquals("1", CountryCallingCodes.forIso("CA"))
        assertEquals("44", CountryCallingCodes.forIso("gb"))
        assertEquals("66", CountryCallingCodes.forIso("th"))
        assertEquals("49", CountryCallingCodes.forIso(" de "))
        assertEquals("353", CountryCallingCodes.forIso("ie"))
    }

    @Test
    fun unknownOrBlankIsNull() {
        assertNull(CountryCallingCodes.forIso(""))
        assertNull(CountryCallingCodes.forIso(null))
        assertNull(CountryCallingCodes.forIso("zz"))
    }

    @Test
    fun codeValidation() {
        assertTrue(CountryCallingCodes.isValidCode("1"))
        assertTrue(CountryCallingCodes.isValidCode("+44"))
        assertTrue(CountryCallingCodes.isValidCode("353"))
        assertFalse(CountryCallingCodes.isValidCode(""))
        assertFalse(CountryCallingCodes.isValidCode("1234"))
        assertFalse(CountryCallingCodes.isValidCode("4a"))
    }
}
