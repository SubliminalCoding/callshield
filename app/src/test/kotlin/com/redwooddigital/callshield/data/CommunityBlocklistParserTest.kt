package com.redwooddigital.callshield.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityBlocklistParserTest {

    @Test
    fun parsesOneNumberPerLineAndNormalizes() {
        val parsed = CommunityBlocklistParser.parse(
            """
            +1 (555) 123-4567
            5559876543
            """.trimIndent()
        )

        assertEquals(setOf("+15551234567", "5559876543"), parsed)
    }

    @Test
    fun ignoresBlankLinesAndComments() {
        val parsed = CommunityBlocklistParser.parse(
            """
            # community spam list v1

            +15551234567
            # trailing comment line
            """.trimIndent()
        )

        assertEquals(setOf("+15551234567"), parsed)
    }

    @Test
    fun stripsTrailingInlineComment() {
        val parsed = CommunityBlocklistParser.parse("+15551234567 # known robocaller")

        assertEquals(setOf("+15551234567"), parsed)
    }

    @Test
    fun keepsFirstColumnOfCsvFormat() {
        val parsed = CommunityBlocklistParser.parse("+15551234567,Robocaller Inc")

        assertEquals(setOf("+15551234567"), parsed)
    }

    @Test
    fun dropsLinesThatDoNotNormalizeToANumber() {
        val parsed = CommunityBlocklistParser.parse(
            """
            not-a-number-just-letters
            +15551234567
            """.trimIndent()
        )

        assertEquals(setOf("+15551234567"), parsed)
    }

    @Test
    fun dropsDigitlessEntries() {
        val parsed = CommunityBlocklistParser.parse(
            """
            +
            ++ # bad entry
            +15551234567
            """.trimIndent()
        )

        assertEquals(setOf("+15551234567"), parsed)
    }

    @Test
    fun deduplicatesEquivalentlyFormattedNumbers() {
        val parsed = CommunityBlocklistParser.parse(
            """
            +1 (555) 123-4567
            +15551234567
            """.trimIndent()
        )

        assertEquals(setOf("+15551234567"), parsed)
    }

    @Test
    fun emptyInputProducesEmptySet() {
        assertTrue(CommunityBlocklistParser.parse("").isEmpty())
    }
}
