package com.redwooddigital.callshield.data

import java.io.File
import kotlin.io.path.createTempDirectory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CommunityBlocklistStoreTest {
    @Test
    fun importMergesOnlyNewParsedNumbers() {
        val file = File(createTempDirectory().toFile(), "community_blocklist.txt")
        val store = CommunityBlocklistStore(file)

        val firstAdded = store.import(
            """
            +1 (555) 123-4567
            +15551234567 # duplicate after normalization
            not-a-number
            """.trimIndent()
        )
        val secondAdded = store.import(
            """
            +15551234567
            +15559876543,Robocaller
            """.trimIndent()
        )

        assertEquals(1, firstAdded)
        assertEquals(1, secondAdded)
        assertEquals(setOf("+15551234567", "+15559876543"), store.currentNumbers())
    }

    @Test
    fun currentNumbersTrimsStoredLinesAndDropsBlanks() {
        val file = File(createTempDirectory().toFile(), "community_blocklist.txt")
        file.writeText("\n +15551234567 \n\n+15559876543\n")

        val numbers = CommunityBlocklistStore(file).currentNumbers()

        assertEquals(setOf("+15551234567", "+15559876543"), numbers)
    }

    @Test
    fun currentNumbersDropsDigitlessStoredEntries() {
        val file = File(createTempDirectory().toFile(), "community_blocklist.txt")
        file.writeText("\n+\n++\n+15551234567\n")

        val numbers = CommunityBlocklistStore(file).currentNumbers()

        assertEquals(setOf("+15551234567"), numbers)
    }

    @Test
    fun clearDeletesStoredBlocklist() {
        val file = File(createTempDirectory().toFile(), "community_blocklist.txt")
        val store = CommunityBlocklistStore(file)
        store.import("+15551234567")

        store.clear()

        assertFalse(file.exists())
        assertEquals(emptySet<String>(), store.currentNumbers())
    }

    @Test
    fun importReturnsZeroWhenBlocklistCannotBePersisted() {
        val tempDir = createTempDirectory().toFile()
        val unwritableTarget = File(tempDir, "community_blocklist.txt").apply {
            mkdir()
        }

        val added = CommunityBlocklistStore(unwritableTarget).import("+15551234567")

        assertEquals(0, added)
    }
}
