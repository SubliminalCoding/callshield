package com.redwooddigital.callshield.backup

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Raised when a backup can't be decrypted (wrong passphrase, not a backup, or tampered). */
class BackupDecryptException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Passphrase-based authenticated encryption for backups (AES-256-GCM with a
 * PBKDF2 key). Uses only `javax.crypto` / `java.security`, so it is fully
 * JVM-unit-testable.
 *
 * Passphrase (not the device keystore) is deliberate: a backup must decrypt on a
 * DIFFERENT phone/profile (the whole point — "install in both profiles" and
 * migration). Keystore-bound keys never leave the device, so they cannot.
 *
 * On-disk layout: MAGIC(4) | salt(16) | iv(12) | AES-GCM ciphertext+tag.
 */
object BackupCrypto {
    private val MAGIC = byteArrayOf('C'.code.toByte(), 'S'.code.toByte(), 'B'.code.toByte(), 1)
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val GCM_TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 210_000
    private const val KEY_BITS = 256

    private val secureRandom = SecureRandom()

    fun encrypt(plaintext: ByteArray, passphrase: CharArray): ByteArray {
        val salt = ByteArray(SALT_LEN).also(secureRandom::nextBytes)
        val iv = ByteArray(IV_LEN).also(secureRandom::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(passphrase, salt), GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)
        return MAGIC + salt + iv + ciphertext
    }

    fun decrypt(data: ByteArray, passphrase: CharArray): ByteArray {
        val headerLen = MAGIC.size + SALT_LEN + IV_LEN
        if (data.size <= headerLen) {
            throw BackupDecryptException("This file is too small to be a CallShield backup.")
        }
        if (!data.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) {
            throw BackupDecryptException("This isn't a CallShield backup file.")
        }
        val salt = data.copyOfRange(MAGIC.size, MAGIC.size + SALT_LEN)
        val iv = data.copyOfRange(MAGIC.size + SALT_LEN, headerLen)
        val ciphertext = data.copyOfRange(headerLen, data.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(passphrase, salt), GCMParameterSpec(GCM_TAG_BITS, iv))
        return try {
            cipher.doFinal(ciphertext)
        } catch (e: Exception) {
            // GCM tag mismatch -> wrong passphrase or a damaged/tampered file.
            throw BackupDecryptException("Wrong passphrase, or the backup file is damaged.", e)
        }
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(
            PBEKeySpec(passphrase, salt, PBKDF2_ITERATIONS, KEY_BITS),
        ).encoded
        return SecretKeySpec(keyBytes, "AES")
    }
}

/** Ties serialization and encryption together: the bytes written to / read from a file. */
object BlocklistBackupCodec {
    fun encode(backup: BlocklistBackup, passphrase: CharArray): ByteArray {
        // Never produce a backup protected by an empty secret. If the passphrase
        // was lost across an Activity recreation (callshield-3rx), fail loudly
        // here instead of silently encrypting with nothing.
        require(passphrase.isNotEmpty()) {
            "Refusing to encrypt a backup with an empty passphrase."
        }
        return BackupCrypto.encrypt(
            BlocklistBackupSerializer.toJson(backup).toByteArray(Charsets.UTF_8),
            passphrase,
        )
    }

    fun decode(data: ByteArray, passphrase: CharArray): BlocklistBackup =
        BlocklistBackupSerializer.fromJson(
            String(BackupCrypto.decrypt(data, passphrase), Charsets.UTF_8),
        )
}
