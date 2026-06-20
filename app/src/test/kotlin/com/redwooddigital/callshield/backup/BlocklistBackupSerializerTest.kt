package com.redwooddigital.callshield.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BlocklistBackupSerializerTest {

    private fun sampleBackup() = BlocklistBackup(
        entries = listOf(
            BackupEntry("blocked", "+15551234567", "(555) 123-4567", "Spammer \"Bob\"", 1_000L),
            BackupEntry("allowed", "+15557654321", "+1 555 765 4321", null, 2_000L),
            BackupEntry("blocked_prefix", "+44", "+44", null, 3_000L),
        ),
        settings = BackupSettings(
            blockedCallAction = "SILENCE",
            skipBlockedCallLog = true,
            skipBlockedCallNotification = false,
            autoBlockFailedVerification = true,
            blockWithheldNumbers = false,
            blockNeighborSpoofNumbers = true,
            ownNumber = "+15550000000",
            blockedCallAlertsEnabled = false,
            contactsOnlyMode = true,
        ),
    )

    @Test
    fun roundTrip_isIdentity() {
        val backup = sampleBackup()
        val restored = BlocklistBackupSerializer.fromJson(BlocklistBackupSerializer.toJson(backup))
        assertEquals(backup, restored)
    }

    @Test
    fun roundTrip_withoutSettings() {
        val backup = BlocklistBackup(
            entries = listOf(BackupEntry("blocked", "+15551112222", "555-111-2222", "Work", 5L)),
            settings = null,
        )
        val restored = BlocklistBackupSerializer.fromJson(BlocklistBackupSerializer.toJson(backup))
        assertEquals(backup, restored)
        assertNull(restored.settings)
    }

    @Test
    fun emptyBackup_roundTrips() {
        val backup = BlocklistBackup(entries = emptyList(), settings = null)
        val restored = BlocklistBackupSerializer.fromJson(BlocklistBackupSerializer.toJson(backup))
        assertEquals(emptyList<BackupEntry>(), restored.entries)
    }

    @Test
    fun malformedJson_throwsFormatException() {
        assertThrows(BackupFormatException::class.java) {
            BlocklistBackupSerializer.fromJson("{not valid json")
        }
    }

    @Test
    fun missingVersion_throwsFormatException() {
        assertThrows(BackupFormatException::class.java) {
            BlocklistBackupSerializer.fromJson("""{"entries":[]}""")
        }
    }

    @Test
    fun futureVersion_throwsFormatException() {
        assertThrows(BackupFormatException::class.java) {
            BlocklistBackupSerializer.fromJson("""{"version":999,"entries":[]}""")
        }
    }

    @Test
    fun nonObjectRoot_throwsFormatException() {
        assertThrows(BackupFormatException::class.java) {
            BlocklistBackupSerializer.fromJson("""[1,2,3]""")
        }
    }
}
