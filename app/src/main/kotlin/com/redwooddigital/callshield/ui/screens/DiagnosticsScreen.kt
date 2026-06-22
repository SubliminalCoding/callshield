package com.redwooddigital.callshield.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.PhoneNumberEntryFormatter
import com.redwooddigital.callshield.ui.components.PrimaryButton
import com.redwooddigital.callshield.ui.components.ScreenScaffold
import com.redwooddigital.callshield.ui.components.SecondaryButton
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.diagnostics.DiagnosticNumberOutcome
import com.redwooddigital.callshield.ui.diagnostics.DiagnosticNumberTester
import java.time.LocalDateTime

@Composable
fun DiagnosticsScreen(
    state: CallShieldUiState,
    actions: CallShieldActions,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(modifier = modifier) {
        SectionCard(
            title = "Setup health",
            subtitle = "Check the things that make call blocking reliable.",
            icon = Icons.Filled.CheckCircle,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DiagnosticStatusRow(
                    title = "Call screening role",
                    detail = if (state.roleIsHeld) {
                        "CallShield is allowed to screen your incoming calls."
                    } else {
                        "Turn this on so CallShield can screen your calls."
                    },
                    healthy = state.roleIsHeld,
                    actionText = if (!state.roleIsHeld && state.role.actionEnabled) state.role.actionText else null,
                    onAction = actions.onRequestRole,
                )
                DiagnosticStatusRow(
                    title = "Contact screening gate",
                    detail = if (state.diagnostics.readContactsGranted) {
                        "Saved contacts can reach CallShield too."
                    } else {
                        "Grant contacts so Android routes saved-contact calls to CallShield."
                    },
                    healthy = state.diagnostics.readContactsGranted,
                    actionText = if (state.diagnostics.readContactsGranted) null else "Grant contacts",
                    onAction = actions.onRequestContactsForScreening,
                )
                DiagnosticStatusRow(
                    title = "Blocked-call alerts",
                    detail = if (state.diagnostics.postNotificationsGranted) {
                        "Notifications are available when blocked-call alerts are on."
                    } else {
                        "Grant notifications if you want a visible alert after blocked calls."
                    },
                    healthy = state.diagnostics.postNotificationsGranted,
                    actionText = if (state.diagnostics.postNotificationsGranted) null else "Grant alerts",
                    onAction = actions.onRequestNotificationsPermission,
                )
                DiagnosticStatusRow(
                    title = "Battery optimization",
                    detail = if (state.diagnostics.batteryOptimizationExempt) {
                        "Android is not restricting CallShield in the background."
                    } else {
                        "Allow an exemption so Android is less likely to stop the screener between calls."
                    },
                    healthy = state.diagnostics.batteryOptimizationExempt,
                    actionText = if (state.diagnostics.shouldPromptBatteryOptimization) "Allow" else null,
                    onAction = actions.onRequestBatteryOptimizationExemption,
                )
                DiagnosticStatusRow(
                    title = "Rules loaded",
                    detail = "${state.diagnostics.totalStoredRuleCount} local rule${if (state.diagnostics.totalStoredRuleCount == 1) "" else "s"} available for checks.",
                    healthy = state.diagnostics.blocklistCountLoaded,
                )
            }
        }

        TestNumberCard(state)

        SectionCard(
            title = "Loaded rule summary",
            subtitle = "Useful when checking whether the service sees the same rules as the app.",
            icon = Icons.Filled.Info,
        ) {
            Text(
                text = state.diagnostics.ruleSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DiagnosticStatusRow(
    title: String,
    detail: String,
    healthy: Boolean,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (healthy) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null,
                tint = if (healthy) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (actionText != null && onAction != null) {
                SecondaryButton(text = actionText, onClick = onAction)
            }
        }
    }
}

@Composable
private fun TestNumberCard(state: CallShieldUiState) {
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var outcome by remember { mutableStateOf<DiagnosticNumberOutcome?>(null) }

    SectionCard(
        title = "Test a number",
        subtitle = "Run the current local rules without waiting for a real call.",
        icon = Icons.Filled.Phone,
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
        PrimaryButton(
            text = "Test number",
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
        )
        outcome?.let { result ->
            DiagnosticOutcomeCard(
                outcome = result,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun DiagnosticOutcomeCard(
    outcome: DiagnosticNumberOutcome,
    modifier: Modifier = Modifier,
) {
    val blocked = outcome.decision.shouldBlock
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (blocked) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "${outcome.headline} - ${outcome.detail}",
                style = MaterialTheme.typography.titleMedium,
                color = if (blocked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                text = "Normalized as ${outcome.normalizedNumber.ifBlank { "hidden or unknown" }}",
                style = MaterialTheme.typography.bodyMedium,
                color = if (blocked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}
