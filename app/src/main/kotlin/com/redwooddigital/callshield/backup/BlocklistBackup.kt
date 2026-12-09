package com.redwooddigital.callshield.backup

/** Raised when a file is not a readable CallShield backup (corrupt, wrong type, or too new). */
class BackupFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** One exported rule (blocked/allowed number or prefix). */
data class BackupEntry(
    val listType: String,
    val normalizedNumber: String,
    val displayNumber: String,
    val label: String?,
    val createdAtEpochMillis: Long,
)

/** Exported call-handling + screening-mode settings. */
data class BackupSettings(
    val blockedCallAction: String,
    val skipBlockedCallLog: Boolean,
    val skipBlockedCallNotification: Boolean,
    val autoBlockFailedVerification: Boolean,
    val blockWithheldNumbers: Boolean,
    val blockNeighborSpoofNumbers: Boolean,
    val ownNumber: String,
    val blockedCallAlertsEnabled: Boolean,
    val contactsOnlyMode: Boolean,
    // Added in 0.1.1. Null = not in this backup (older file): leave the current value alone.
    val letRepeatCallersThrough: Boolean? = null,
    val blockInternationalCalls: Boolean? = null,
    val homeCountryCode: String? = null,
)

/** The whole exportable picture: a version, every rule, and (optionally) settings. */
data class BlocklistBackup(
    val version: Int = CURRENT_VERSION,
    val entries: List<BackupEntry>,
    val settings: BackupSettings?,
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

/**
 * Versioned JSON (de)serializer for a [BlocklistBackup]. Pure — no Android, no
 * `org.json` — so the round-trip is fully unit-testable. Unknown/too-new
 * versions and malformed input fail loudly with [BackupFormatException].
 */
object BlocklistBackupSerializer {

    fun toJson(backup: BlocklistBackup): String {
        val root = linkedMapOf<String, Any?>(
            "version" to backup.version,
            "entries" to backup.entries.map { e ->
                linkedMapOf<String, Any?>(
                    "listType" to e.listType,
                    "normalizedNumber" to e.normalizedNumber,
                    "displayNumber" to e.displayNumber,
                    "label" to e.label,
                    "createdAtEpochMillis" to e.createdAtEpochMillis,
                )
            },
        )
        backup.settings?.let { s ->
            root["settings"] = linkedMapOf<String, Any?>(
                "blockedCallAction" to s.blockedCallAction,
                "skipBlockedCallLog" to s.skipBlockedCallLog,
                "skipBlockedCallNotification" to s.skipBlockedCallNotification,
                "autoBlockFailedVerification" to s.autoBlockFailedVerification,
                "blockWithheldNumbers" to s.blockWithheldNumbers,
                "blockNeighborSpoofNumbers" to s.blockNeighborSpoofNumbers,
                "ownNumber" to s.ownNumber,
                "blockedCallAlertsEnabled" to s.blockedCallAlertsEnabled,
                "contactsOnlyMode" to s.contactsOnlyMode,
                "letRepeatCallersThrough" to s.letRepeatCallersThrough,
                "blockInternationalCalls" to s.blockInternationalCalls,
                "homeCountryCode" to s.homeCountryCode,
            )
        }
        return MiniJson.encode(root)
    }

    fun fromJson(json: String): BlocklistBackup {
        val parsed = try {
            MiniJson.parse(json)
        } catch (e: MiniJson.JsonParseException) {
            throw BackupFormatException("This file isn't a valid CallShield backup.", e)
        }
        val root = parsed as? Map<*, *>
            ?: throw BackupFormatException("Backup contents must be a JSON object.")

        val version = (root["version"] as? Number)?.toInt()
            ?: throw BackupFormatException("Backup is missing its version.")
        if (version < 1 || version > BlocklistBackup.CURRENT_VERSION) {
            throw BackupFormatException("This backup was made by a newer version of CallShield (v$version).")
        }

        val rawEntries = root["entries"] as? List<*>
            ?: throw BackupFormatException("Backup has no entries.")
        val entries = rawEntries.map { item ->
            val obj = item as? Map<*, *> ?: throw BackupFormatException("A backup entry is malformed.")
            val normalized = obj["normalizedNumber"] as? String
                ?: throw BackupFormatException("A backup entry is missing its number.")
            BackupEntry(
                listType = obj["listType"] as? String
                    ?: throw BackupFormatException("A backup entry is missing its list type."),
                normalizedNumber = normalized,
                displayNumber = obj["displayNumber"] as? String ?: normalized,
                label = obj["label"] as? String,
                createdAtEpochMillis = (obj["createdAtEpochMillis"] as? Number)?.toLong() ?: 0L,
            )
        }

        val settings = (root["settings"] as? Map<*, *>)?.let { s ->
            BackupSettings(
                blockedCallAction = s["blockedCallAction"] as? String ?: "REJECT",
                skipBlockedCallLog = s["skipBlockedCallLog"] as? Boolean ?: false,
                skipBlockedCallNotification = s["skipBlockedCallNotification"] as? Boolean ?: false,
                autoBlockFailedVerification = s["autoBlockFailedVerification"] as? Boolean ?: false,
                blockWithheldNumbers = s["blockWithheldNumbers"] as? Boolean ?: false,
                blockNeighborSpoofNumbers = s["blockNeighborSpoofNumbers"] as? Boolean ?: false,
                ownNumber = s["ownNumber"] as? String ?: "",
                blockedCallAlertsEnabled = s["blockedCallAlertsEnabled"] as? Boolean ?: true,
                contactsOnlyMode = s["contactsOnlyMode"] as? Boolean ?: false,
                letRepeatCallersThrough = s["letRepeatCallersThrough"] as? Boolean,
                blockInternationalCalls = s["blockInternationalCalls"] as? Boolean,
                homeCountryCode = s["homeCountryCode"] as? String,
            )
        }

        return BlocklistBackup(version = version, entries = entries, settings = settings)
    }
}
