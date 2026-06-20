package com.redwooddigital.callshield.data

import java.io.File
import kotlin.io.path.createTempDirectory
import org.junit.Assert.assertEquals
import org.junit.Test

class CommunityBlocklistStoreTest {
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
