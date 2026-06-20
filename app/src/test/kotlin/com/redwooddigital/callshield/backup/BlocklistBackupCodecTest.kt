package com.redwooddigital.callshield.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class BlocklistBackupCodecTest {

    private val backup = BlocklistBackup(
        entries = listOf(
            BackupEntry("blocked", "+15551234567", "(555) 123-4567", "Spam", 1L),
            BackupEntry("allowed_prefix", "+44", "+44", null, 2L),
        ),
        settings = null,
    )

    @Test
    fun encryptDecrypt_roundTripsToIdentity() {
        val pass = "correct horse battery staple".toCharArray()
        val bytes = BlocklistBackupCodec.encode(backup, pass)
        val restored = BlocklistBackupCodec.decode(bytes, "correct horse battery staple".toCharArray())
        assertEquals(backup, restored)
    }

    @Test
    fun ciphertextIsNotPlaintext() {
        val bytes = BlocklistBackupCodec.encode(backup, "pw".toCharArray())
        val asText = String(bytes, Charsets.ISO_8859_1)
        assertFalse(asText.contains("5551234567"))
        assertFalse(asText.contains("blocked"))
    }

    @Test
    fun wrongPassphrase_throwsDecryptException() {
        val bytes = BlocklistBackupCodec.encode(backup, "right".toCharArray())
        assertThrows(BackupDecryptException::class.java) {
            BlocklistBackupCodec.decode(bytes, "wrong".toCharArray())
        }
    }

    @Test
    fun tamperedCiphertext_throwsDecryptException() {
        val bytes = BlocklistBackupCodec.encode(backup, "pw".toCharArray())
        bytes[bytes.size - 1] = (bytes[bytes.size - 1] + 1).toByte()
        assertThrows(BackupDecryptException::class.java) {
            BlocklistBackupCodec.decode(bytes, "pw".toCharArray())
        }
    }

    @Test
    fun nonBackupBytes_throwDecryptException() {
        assertThrows(BackupDecryptException::class.java) {
            BlocklistBackupCodec.decode("hello world, not a backup".toByteArray(), "pw".toCharArray())
        }
    }

    /**
     * Regression for callshield-3rx: if the passphrase is lost across an Activity
     * recreation while the SAF picker is open, the export callback used to encode
     * with an EMPTY passphrase, silently writing a backup protected by no secret.
     * The codec must refuse to encrypt with an empty passphrase.
     */
    @Test
    fun emptyPassphrase_refusesToEncrypt() {
        assertThrows(IllegalArgumentException::class.java) {
            BlocklistBackupCodec.encode(backup, CharArray(0))
        }
    }
}
