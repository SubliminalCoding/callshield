package com.redwooddigital.callshield.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.backup.BackupEntry
import com.redwooddigital.callshield.backup.BackupSettings
import com.redwooddigital.callshield.backup.BackupImportPolicy
import com.redwooddigital.callshield.backup.BackupMerge
import com.redwooddigital.callshield.backup.BlocklistBackup
import com.redwooddigital.callshield.backup.BlocklistBackupCodec
import com.redwooddigital.callshield.data.CallHandlingSettingsRepository
import com.redwooddigital.callshield.data.ScreeningModeSettings
import com.redwooddigital.callshield.data.StoredNumberEntry
import com.redwooddigital.callshield.data.StoredNumberListType
import com.redwooddigital.callshield.data.StoredNumberRepositories
import com.redwooddigital.callshield.screening.BlockedCallAction
import com.redwooddigital.callshield.screening.CallHandlingSettings
import com.redwooddigital.callshield.screening.ScreeningRulesRefresher
import com.redwooddigital.callshield.ui.backup.BackupPendingImportState
import com.redwooddigital.callshield.ui.backup.BackupPendingImportState.Companion.MODE_NONE
import com.redwooddigital.callshield.ui.components.PrimaryButton
import com.redwooddigital.callshield.ui.components.SecondaryButton
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.backup.BackupImportUiResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BACKUP_MIME = "application/octet-stream"
private const val BACKUP_FILENAME = "callshield-backup.csb"

private enum class PassphraseMode { NONE, EXPORT, IMPORT }

/**
 * Encrypted backup export / import. Self-contained: it owns its SAF launchers and
 * does its DB work off the main thread, so it adds nothing to the shared UI state.
 * Rules are pushed to the screening engine after an import so blocking reflects the
 * imported numbers immediately; the on-screen lists refresh on the next resume.
 */
@Composable
fun BackupSection(
    onImportComplete: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val repo = remember { StoredNumberRepositories.forContext(context) }
    val settingsRepo = remember { CallHandlingSettingsRepository(context) }
    val modeSettings = remember { ScreeningModeSettings(context) }

    var status by remember { mutableStateOf<String?>(null) }
    var modeName by rememberSaveable { mutableStateOf(MODE_NONE) }
    var pendingImportUriString by rememberSaveable { mutableStateOf<String?>(null) }
    fun rememberPendingState(state: BackupPendingImportState) {
        modeName = state.modeName
        pendingImportUriString = state.pendingImportUriString
    }
    // rememberSaveable so the passphrase survives Activity recreation (rotation,
    // process death) while the SAF picker is in front — otherwise the export
    // callback would resume with an empty passphrase (callshield-3rx).
    var passphrase by rememberSaveable { mutableStateOf("") }
    val pendingImportState = BackupPendingImportState(modeName, pendingImportUriString)
    val mode = runCatching { PassphraseMode.valueOf(pendingImportState.modeName) }
        .getOrDefault(PassphraseMode.NONE)

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BACKUP_MIME),
    ) { uri ->
        val pass = passphrase
        passphrase = ""
        if (uri == null) {
            status = "Export cancelled."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            status = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = BlocklistBackupCodec.encode(buildBackup(repo, settingsRepo, modeSettings), pass.toCharArray())
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                        ?: error("Couldn't open the file to write.")
                    "Backup saved. Keep your passphrase safe — it's the only way to restore it."
                }.getOrElse { "Couldn't save the backup: ${it.message}" }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            status = "Import cancelled."
        } else {
            rememberPendingState(BackupPendingImportState.none().withSelectedImport(uri.toString()))
        }
    }

    SectionCard(
        title = "Backup & restore",
        subtitle = "Save your blocklist to an encrypted file, then restore it on another profile or phone.",
        icon = Icons.Filled.Lock,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "The file is encrypted with a passphrase you choose. CallShield never uploads anything — the file goes only where you save it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PrimaryButton(
                text = "Export blocklist",
                onClick = {
                    passphrase = ""
                    rememberPendingState(BackupPendingImportState.export())
                },
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryButton(
                text = "Import blocklist",
                onClick = { importLauncher.launch(arrayOf(BACKUP_MIME, "*/*")) },
                modifier = Modifier.fillMaxWidth(),
            )
            status?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (mode != PassphraseMode.NONE) {
        val importing = mode == PassphraseMode.IMPORT
        PassphraseDialog(
            title = if (importing) "Enter the backup passphrase" else "Choose a passphrase",
            confirmLabel = if (importing) "Import" else "Export",
            value = passphrase,
            onValueChange = { passphrase = it },
            onDismiss = {
                rememberPendingState(pendingImportState.cleared())
                passphrase = ""
            },
            onConfirm = {
                val pass = passphrase
                val importUri = pendingImportState.pendingImportUriString?.let(android.net.Uri::parse)
                rememberPendingState(pendingImportState.cleared())
                if (importing) {
                    passphrase = ""
                    if (importUri != null) {
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runImport(context, repo, settingsRepo, modeSettings, importUri, pass)
                            }
                            status = result.message
                            if (result.shouldRefreshAppState) {
                                onImportComplete()
                            }
                        }
                    }
                } else {
                    // Keep passphrase for the export launcher callback; cleared there.
                    exportLauncher.launch(BACKUP_FILENAME)
                }
            },
        )
    }
}

@Composable
private fun PassphraseDialog(
    title: String,
    confirmLabel: String,
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Used to encrypt and decrypt the backup file. There's no way to recover it if you forget it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    label = { Text("Passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = value.length >= 4) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun buildBackup(
    repo: com.redwooddigital.callshield.data.StoredNumberRepository,
    settingsRepo: CallHandlingSettingsRepository,
    modeSettings: ScreeningModeSettings,
): BlocklistBackup {
    val entries = (
        repo.blockedEntries() + repo.allowedEntries() +
            repo.blockedPrefixEntries() + repo.allowedPrefixEntries()
        ).map { it.toBackupEntry() }
    val s = settingsRepo.currentSettings()
    val settings = BackupSettings(
        blockedCallAction = s.blockedCallAction.name,
        skipBlockedCallLog = s.skipBlockedCallLog,
        skipBlockedCallNotification = s.skipBlockedCallNotification,
        autoBlockFailedVerification = s.autoBlockFailedVerification,
        blockWithheldNumbers = s.blockWithheldNumbers,
        blockNeighborSpoofNumbers = s.blockNeighborSpoofNumbers,
        ownNumber = s.ownNumber,
        blockedCallAlertsEnabled = s.blockedCallAlertsEnabled,
        contactsOnlyMode = modeSettings.isContactsOnlyMode(),
        letRepeatCallersThrough = s.letRepeatCallersThrough,
        blockInternationalCalls = s.blockInternationalCalls,
        homeCountryCode = s.homeCountryCode,
    )
    return BlocklistBackup(entries = entries, settings = settings)
}

private fun runImport(
    context: android.content.Context,
    repo: com.redwooddigital.callshield.data.StoredNumberRepository,
    settingsRepo: CallHandlingSettingsRepository,
    modeSettings: ScreeningModeSettings,
    uri: android.net.Uri,
    passphrase: String,
): BackupImportUiResult = runCatching {
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: error("Couldn't open the file to read.")
    val backup = BlocklistBackupCodec.decode(bytes, passphrase.toCharArray())

    val existing = (
        repo.blockedEntries() + repo.allowedEntries() +
            repo.blockedPrefixEntries() + repo.allowedPrefixEntries()
        ).map { it.toBackupEntry() }
    val previousSettings = settingsRepo.currentSettings()
    val previousContactsOnlyMode = modeSettings.isContactsOnlyMode()
    val writtenEntries = mutableListOf<BackupEntry>()
    val result = BackupMerge.merge(existing, backup.entries)

    val writeSummary = BackupImportPolicy.finalizeImport(
        writes = {
            val summary = BackupImportPolicy.writeEntries(result.added) { entry, raw ->
                val saved = when (entry.listType) {
                    StoredNumberListType.BLOCKED -> repo.upsertBlockedNumber(raw, entry.label)
                    StoredNumberListType.ALLOWED -> repo.upsertAllowedNumber(raw, entry.label)
                    StoredNumberListType.BLOCKED_PREFIX -> repo.upsertBlockedPrefix(raw)
                    StoredNumberListType.ALLOWED_PREFIX -> repo.upsertAllowedPrefix(raw)
                    else -> false
                }
                if (saved) {
                    writtenEntries += entry
                }
                saved
            }
            backup.settings?.let { applySettings(it, settingsRepo, modeSettings) }
            summary
        },
        // Refresh synchronously (we're on Dispatchers.IO) so screening reflects the
        // import before we report success — no stale-rules race (2np).
        refreshRules = { ScreeningRulesRefresher.refreshBlocking(context) },
        rollback = {
            rollbackImport(
                repo = repo,
                settingsRepo = settingsRepo,
                modeSettings = modeSettings,
                writtenEntries = writtenEntries,
                previousSettings = previousSettings,
                previousContactsOnlyMode = previousContactsOnlyMode,
            )
        },
    )

    val added = writeSummary.successful
    val skipped = result.skipped.size
    val failed = writeSummary.failed
    BackupImportUiResult.success(
        "Imported $added ${plural(added, "rule")}." +
            (if (skipped > 0) " Skipped $skipped already on your lists." else "") +
            (if (failed > 0) " Skipped $failed invalid ${plural(failed, "rule")}." else ""),
    )
}.getOrElse { BackupImportUiResult.failure("Couldn't import that file: ${it.message}") }

private fun applySettings(
    s: BackupSettings,
    settingsRepo: CallHandlingSettingsRepository,
    modeSettings: ScreeningModeSettings,
) {
    val action = BlockedCallAction.entries.firstOrNull { it.name == s.blockedCallAction }
        ?: BlockedCallAction.REJECT
    settingsRepo.setBlockedCallAction(action)
    settingsRepo.setSkipBlockedCallLog(s.skipBlockedCallLog)
    settingsRepo.setSkipBlockedCallNotification(s.skipBlockedCallNotification)
    settingsRepo.setAutoBlockFailedVerification(s.autoBlockFailedVerification)
    settingsRepo.setBlockWithheldNumbers(s.blockWithheldNumbers)
    settingsRepo.setBlockNeighborSpoofNumbers(s.blockNeighborSpoofNumbers)
    settingsRepo.setOwnNumber(s.ownNumber)
    settingsRepo.setBlockedCallAlertsEnabled(s.blockedCallAlertsEnabled)
    s.letRepeatCallersThrough?.let(settingsRepo::setLetRepeatCallersThrough)
    s.blockInternationalCalls?.let(settingsRepo::setBlockInternationalCalls)
    s.homeCountryCode?.let(settingsRepo::setHomeCountryCode)
    modeSettings.setContactsOnlyMode(s.contactsOnlyMode)
}

private fun rollbackImport(
    repo: com.redwooddigital.callshield.data.StoredNumberRepository,
    settingsRepo: CallHandlingSettingsRepository,
    modeSettings: ScreeningModeSettings,
    writtenEntries: List<BackupEntry>,
    previousSettings: CallHandlingSettings,
    previousContactsOnlyMode: Boolean,
) {
    writtenEntries.asReversed().forEach { entry ->
        when (entry.listType) {
            StoredNumberListType.BLOCKED -> repo.deleteBlockedNumber(entry.normalizedNumber)
            StoredNumberListType.ALLOWED -> repo.deleteAllowedNumber(entry.normalizedNumber)
            StoredNumberListType.BLOCKED_PREFIX -> repo.deleteBlockedPrefix(entry.normalizedNumber)
            StoredNumberListType.ALLOWED_PREFIX -> repo.deleteAllowedPrefix(entry.normalizedNumber)
        }
    }
    restoreSettings(previousSettings, previousContactsOnlyMode, settingsRepo, modeSettings)
}

private fun restoreSettings(
    s: CallHandlingSettings,
    contactsOnlyMode: Boolean,
    settingsRepo: CallHandlingSettingsRepository,
    modeSettings: ScreeningModeSettings,
) {
    settingsRepo.setBlockedCallAction(s.blockedCallAction)
    settingsRepo.setSkipBlockedCallLog(s.skipBlockedCallLog)
    settingsRepo.setSkipBlockedCallNotification(s.skipBlockedCallNotification)
    settingsRepo.setAutoBlockFailedVerification(s.autoBlockFailedVerification)
    settingsRepo.setBlockWithheldNumbers(s.blockWithheldNumbers)
    settingsRepo.setBlockNeighborSpoofNumbers(s.blockNeighborSpoofNumbers)
    settingsRepo.setOwnNumber(s.ownNumber)
    settingsRepo.setBlockedCallAlertsEnabled(s.blockedCallAlertsEnabled)
    settingsRepo.setQuietHoursSchedule(s.quietHoursSchedule)
    settingsRepo.setLetRepeatCallersThrough(s.letRepeatCallersThrough)
    settingsRepo.setBlockInternationalCalls(s.blockInternationalCalls)
    settingsRepo.setHomeCountryCode(s.homeCountryCode)
    modeSettings.setContactsOnlyMode(contactsOnlyMode)
}

private fun plural(count: Int, word: String): String = if (count == 1) word else "${word}s"

private fun StoredNumberEntry.toBackupEntry(): BackupEntry =
    BackupEntry(
        listType = listType,
        normalizedNumber = normalizedNumber,
        displayNumber = displayNumber,
        label = label,
        createdAtEpochMillis = createdAtEpochMillis,
    )
