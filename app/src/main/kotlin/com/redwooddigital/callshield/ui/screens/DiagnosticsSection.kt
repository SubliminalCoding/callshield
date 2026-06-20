package com.redwooddigital.callshield.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.redwooddigital.callshield.screening.ScreeningRulesRefresher
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.PermissionPromptOutcome
import com.redwooddigital.callshield.ui.PhoneNumberEntryFormatter
import com.redwooddigital.callshield.ui.permissionPromptOutcome
import com.redwooddigital.callshield.ui.components.PrimaryButton
import com.redwooddigital.callshield.ui.components.SecondaryButton
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.diagnostics.DiagnosticNumberOutcome
import com.redwooddigital.callshield.ui.diagnostics.DiagnosticNumberTester
import java.time.LocalDateTime

/**
 * Self-diagnosis for the silent-failure cases (role, contacts gate, number
 * format) that previously took a debugging session to spot. A live health-check
 * panel plus a "Test a number" field that runs the REAL [BlockDecider] against
 * the currently loaded rules — never a re-implementation.
 *
 * Deliberately self-contained: it reads permission/role status straight from the
 * [LocalContext] and reuses the existing [CallShieldActions.onRequestRole], so it
 * adds nothing to the shared UI state. Recomposes (and re-checks status) whenever
 * the host screen's snapshot changes — i.e. on every Activity resume.
 */
@Composable
fun DiagnosticsSection(
    state: CallShieldUiState,
    actions: CallShieldActions,
) {
    val context = LocalContext.current

    // Make sure the UI process has the current rules loaded so "Test a number"
    // reflects reality (the screening service loads these per-call; the UI does
    // not otherwise need them).
    androidx.compose.runtime.LaunchedEffect(Unit) {
        ScreeningRulesRefresher.refreshAsync(context)
    }

    // Bumped by the permission launchers so status re-reads after a grant.
    var refreshTick by remember { mutableIntStateOf(0) }

    val contactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        // Re-read the status row AND, on a fresh grant, reload screening rules so
        // saved-contact screening picks up the now-visible contacts this session
        // instead of staying stale until the next resume (callshield-1n2).
        onDiagnosticsContactsResult(
            granted = granted,
            bumpStatus = { refreshTick++ },
            refreshScreeningRules = { ScreeningRulesRefresher.refreshBlocking(context) },
            refreshState = actions.onRefreshState,
        )
        // A permanent denial shows no system dialog; route the user to app
        // settings instead of leaving a dead Grant button (callshield-2ek).
        if (deniedPermanently(context, granted, Manifest.permission.READ_CONTACTS)) {
            explainAndOpenSettings(
                context,
                "Turn on Contacts access in Settings so CallShield can screen calls from saved contacts.",
            )
        }
    }
    val notificationsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        refreshTick++
        if (deniedPermanently(context, granted, Manifest.permission.POST_NOTIFICATIONS)) {
            explainAndOpenSettings(
                context,
                "Turn on notifications in Settings so CallShield can alert you about blocked calls.",
            )
        }
    }

    // Read refreshTick so a grant forces recomputation; the host snapshot
    // changing on resume also recomposes us and re-reads the permissions.
    @Suppress("UNUSED_EXPRESSION")
    refreshTick
    val roleHeld = state.roleIsHeld
    val contactsGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CONTACTS,
    ) == PackageManager.PERMISSION_GRANTED
    val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    val blocklistCount = state.blockedEntries.size

    SectionCard(
        title = "Setup health-check",
        subtitle = "Confirm CallShield can actually block calls in this profile.",
        icon = Icons.Filled.Build,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StatusCheckRow(
                ok = roleHeld,
                label = "Call screening turned on",
                statusText = if (roleHeld) {
                    "CallShield is the active call screener here."
                } else {
                    "CallShield can't see calls until you turn it on in this profile."
                },
                fixLabel = "Turn on".takeUnless { roleHeld },
                onFix = actions.onRequestRole.takeUnless { roleHeld },
            )
            StatusCheckRow(
                ok = contactsGranted,
                label = "Contacts access granted",
                statusText = if (contactsGranted) {
                    "CallShield can screen calls from saved contacts too."
                } else {
                    "Without this, blocking a saved contact silently fails — the call never reaches CallShield."
                },
                fixLabel = "Grant".takeUnless { contactsGranted },
                onFix = { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) }
                    .takeUnless { contactsGranted },
            )
            StatusCheckRow(
                ok = notificationsEnabled,
                label = "Blocked-call alerts allowed",
                statusText = if (notificationsEnabled) {
                    "CallShield can tell you when it blocks a call."
                } else {
                    "Turn on notifications to be warned about blocked calls and ignore their voicemail."
                },
                fixLabel = "Allow".takeUnless { notificationsEnabled },
                onFix = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openAppNotificationSettings(context)
                    }
                }.takeUnless { notificationsEnabled },
            )
            StatusCheckRow(
                ok = true,
                label = "Blocklist loaded",
                statusText = when (blocklistCount) {
                    0 -> "No numbers blocked yet — add some on the Blocklist tab."
                    1 -> "1 number on your blocklist."
                    else -> "$blocklistCount numbers on your blocklist."
                },
            )
            Text(
                text = "Rules loaded — ${state.diagnostics.ruleSummary}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    TestANumberCard(state)
}

@Composable
private fun TestANumberCard(state: CallShieldUiState) {
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var outcome by remember { mutableStateOf<DiagnosticNumberOutcome?>(null) }

    SectionCard(
        title = "Test a number",
        subtitle = "See exactly what CallShield would do with a call from this number.",
        icon = Icons.Filled.Search,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = PhoneNumberEntryFormatter.formatForEditing(it)
                error = null
                outcome = null
            },
            label = { Text("Phone number") },
            placeholder = { Text("(555) 123-4567") },
            singleLine = true,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )
        Column(modifier = Modifier.padding(top = 12.dp)) {
            PrimaryButton(
                text = "Test this number",
                onClick = {
                    val raw = PhoneNumberEntryFormatter.valueForSubmit(text)
                    if (raw.isBlank()) {
                        error = "Enter a phone number to test."
                        outcome = null
                        return@PrimaryButton
                    }
                    error = null
                    outcome = DiagnosticNumberTester.test(
                        rawNumber = raw,
                        ruleSets = state.diagnostics.ruleSets,
                        settings = state.settings,
                        currentTime = LocalDateTime.now(),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        outcome?.let { result ->
            val blocked = result.decision.shouldBlock
            val container = if (blocked) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.tertiaryContainer
            }
            val onContainer = if (blocked) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onTertiaryContainer
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                shape = MaterialTheme.shapes.medium,
                color = container,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (blocked) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = onContainer,
                    )
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text(
                            text = result.headline,
                            style = MaterialTheme.typography.titleMedium,
                            color = onContainer,
                        )
                        Text(
                            text = result.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = onContainer,
                        )
                        Text(
                            text = "Normalized as ${result.normalizedNumber.ifBlank { "hidden or unknown" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = onContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCheckRow(
    ok: Boolean,
    label: String,
    statusText: String,
    fixLabel: String? = null,
    onFix: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.Warning,
            contentDescription = if (ok) "Healthy" else "Needs attention",
            tint = if (ok) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
        )
        Column(
            modifier = Modifier
                .padding(start = 12.dp)
                .weight(1f),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (fixLabel != null && onFix != null) {
            androidx.compose.foundation.layout.Spacer(Modifier.size(12.dp))
            SecondaryButton(text = fixLabel, onClick = onFix)
        }
    }
}

private fun openAppNotificationSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

/**
 * True when a just-returned permission request was permanently denied (no dialog
 * shown), so the only way forward is the app's settings page (callshield-2ek).
 */
private fun deniedPermanently(
    context: android.content.Context,
    granted: Boolean,
    permission: String,
): Boolean {
    val showRationale = context.findActivity()?.shouldShowRequestPermissionRationale(permission) ?: false
    return permissionPromptOutcome(granted, showRationale) == PermissionPromptOutcome.DIRECT_TO_SETTINGS
}

private fun explainAndOpenSettings(context: android.content.Context, message: String) {
    android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = android.net.Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun android.content.Context.findActivity(): android.app.Activity? {
    var current: android.content.Context? = this
    while (current is android.content.ContextWrapper) {
        if (current is android.app.Activity) return current
        current = current.baseContext
    }
    return null
}
