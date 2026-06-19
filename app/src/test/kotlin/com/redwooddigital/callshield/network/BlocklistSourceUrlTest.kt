package com.redwooddigital.callshield.network

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlocklistSourceUrlTest {

    @Test
    fun allowsHttpsUrlWithHost() {
        assertTrue(BlocklistSourceUrl.isAllowed("https://example.org/blocklist.txt"))
    }

    @Test
    fun trimsSurroundingWhitespace() {
        assertTrue(BlocklistSourceUrl.isAllowed("  https://example.org/list  "))
    }

    @Test
    fun rejectsPlainHttp() {
        assertFalse(BlocklistSourceUrl.isAllowed("http://example.org/blocklist.txt"))
    }

    @Test
    fun rejectsNonHttpSchemes() {
        assertFalse(BlocklistSourceUrl.isAllowed("file:///etc/passwd"))
        assertFalse(BlocklistSourceUrl.isAllowed("ftp://example.org/list"))
        assertFalse(BlocklistSourceUrl.isAllowed("data:text/plain,+15551234567"))
    }

    @Test
    fun rejectsMissingHost() {
        assertFalse(BlocklistSourceUrl.isAllowed("https:///nohost"))
    }

    @Test
    fun rejectsBlankAndGarbage() {
        assertFalse(BlocklistSourceUrl.isAllowed(""))
        assertFalse(BlocklistSourceUrl.isAllowed("   "))
        assertFalse(BlocklistSourceUrl.isAllowed("not a url"))
    }
}
