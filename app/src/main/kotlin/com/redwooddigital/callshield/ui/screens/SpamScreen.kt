package com.redwooddigital.callshield.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.StoredNumberInput
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.PhoneNumberEntryFormatter
import com.redwooddigital.callshield.ui.components.EmptyState
import com.redwooddigital.callshield.ui.components.NumberEntryField
import com.redwooddigital.callshield.ui.components.NumberRow
import com.redwooddigital.callshield.ui.components.PrimaryButton
import com.redwooddigital.callshield.ui.components.ScreenScaffold
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.components.ToggleCard

@Composable
fun SpamScreen(
    state: CallShieldUiState,
    actions: CallShieldActions,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(modifier = modifier) {
        SectionCard(
            title = "Spam rules",
            subtitle = "Stop suspicious calls before they interrupt you.",
            icon = Icons.Filled.Warning,
            trailing = {
                ActiveRulesPill(activeCount = activeSpamRuleCount(state))
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ToggleCard(
                    title = "Block failed caller checks",
                    description = "Block calls when the phone network says the caller ID failed its check.",
                    checked = state.settings.autoBlockFailedVerification,
                    onCheckedChange = actions.onToggleFailedVerification,
                    icon = Icons.Filled.Warning,
                )
                ToggleCard(
                    title = "Block hidden callers",
                    description = "Block calls that do not show a phone number.",
                    checked = state.settings.blockWithheldNumbers,
                    onCheckedChange = actions.onToggleWithheld,
                    icon = Icons.Filled.Lock,
                )
                ToggleCard(
                    title = "Block lookalike local numbers",
                    description = "Block calls that copy your area code and first three digits.",
                    checked = state.settings.blockNeighborSpoofNumbers,
                    onCheckedChange = actions.onToggleNeighborSpoof,
                    icon = Icons.Filled.Person,
                )
            }
        }

        SectionCard(
            title = "Blocked-call alerts",
            subtitle = "Know when a call was stopped so you can ignore any voicemail.",
            icon = Icons.Filled.Notifications,
        ) {
            ToggleCard(
                title = "Alert me about blocked calls",
                description = "Show a notification when CallShield blocks a call.",
                checked = state.settings.blockedCallAlertsEnabled,
                onCheckedChange = actions.onToggleBlockedCallAlerts,
                icon = Icons.Filled.Notifications,
            )
        }

        OwnNumberCard(state, actions)

        SectionCard(
            title = "Blocked area and country codes",
            subtitle = "Block a whole country code, area code, or business range.",
            icon = Icons.Filled.Lock,
        ) {
            NumberEntryField(
                label = "Code or range to block",
                placeholder = "+44",
                buttonText = "Block code",
                onSubmit = actions.onAddBlockedPrefix,
                errorText = "Enter an area or country code like +44 or +1 555.",
                formatInput = { it },
                valueForSubmit = { it.trim() },
            )
            PrefixList(
                entries = state.blockedPrefixEntries,
                actions = actions,
                emptyIcon = Icons.Filled.Lock,
                emptyTitle = "No blocked codes yet",
                emptyMessage = "Add a country code, area code, or range above when one keeps bothering you.",
            )
        }

        SectionCard(
            title = "Always allowed codes",
            subtitle = "Let trusted country codes, area codes, or ranges ring normally.",
            icon = Icons.Filled.Lock,
        ) {
            NumberEntryField(
                label = "Code or range to allow",
                placeholder = "+44 20",
                buttonText = "Allow code",
                onSubmit = actions.onAddAllowedPrefix,
                errorText = "Enter an area or country code like +44 or +1 555.",
                formatInput = { it },
                valueForSubmit = { it.trim() },
            )
            PrefixList(
                entries = state.allowedPrefixEntries,
                actions = actions,
                emptyIcon = Icons.Filled.CheckCircle,
                emptyTitle = "No allowed codes yet",
                emptyMessage = "Add a trusted code or range when you want those calls to ring normally.",
            )
        }
    }
}

@Composable
private fun PrefixList(
    entries: List<com.redwooddigital.callshield.data.StoredNumberEntry>,
    actions: CallShieldActions,
    emptyIcon: ImageVector,
    emptyTitle: String,
    emptyMessage: String,
) {
    if (entries.isEmpty()) {
        EmptyState(
            icon = emptyIcon,
            title = emptyTitle,
            message = emptyMessage,
            modifier = Modifier.padding(top = 12.dp),
        )
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 12.dp),
        ) {
            entries.forEach { entry ->
                NumberRow(
                    number = entry.displayNumber.ifBlank { entry.normalizedNumber },
                    onRemove = { actions.onRemovePrefix(entry) },
                )
            }
        }
    }
}

@Composable
private fun OwnNumberCard(state: CallShieldUiState, actions: CallShieldActions) {
    var text by remember(state.settings.ownNumber) { mutableStateOf(state.settings.ownNumber) }
    var error by remember(state.settings.ownNumber) { mutableStateOf<String?>(null) }

    SectionCard(
        title = "Your number",
        subtitle = ownNumberSubtitle(state),
        icon = Icons.Filled.Person,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = PhoneNumberEntryFormatter.formatForEditing(it)
                error = null
            },
            label = { Text("Your phone number") },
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
                text = "Save your number",
                onClick = {
                    val raw = PhoneNumberEntryFormatter.valueForSubmit(text)
                    if (raw.isNotBlank() && StoredNumberInput.normalizedOrNull(raw) == null) {
                        error = "Enter a phone number like (555) 123-4567. For numbers outside the US, add the country code."
                        return@PrimaryButton
                    }
                    error = null
                    actions.onSaveOwnNumber(raw)
                },
            )
        }
        Text(
            text = if (state.settings.blockNeighborSpoofNumbers) {
                "Lookalike local blocking is on. This number helps CallShield spot callers copying your area code and prefix."
            } else {
                "Lookalike local blocking is off. You can still save this now and turn the rule on later."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun ActiveRulesPill(activeCount: Int) {
    val label = when (activeCount) {
        0 -> "All off"
        1 -> "1 on"
        else -> "$activeCount on"
    }
    val hasActiveRules = activeCount > 0
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (hasActiveRules) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (hasActiveRules) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

private fun activeSpamRuleCount(state: CallShieldUiState): Int {
    var count = 0
    if (state.settings.autoBlockFailedVerification) count++
    if (state.settings.blockWithheldNumbers) count++
    if (state.settings.blockNeighborSpoofNumbers) count++
    count += state.blockedPrefixEntries.size
    count += state.allowedPrefixEntries.size
    return count
}

private fun ownNumberSubtitle(state: CallShieldUiState): String =
    when {
        state.settings.blockNeighborSpoofNumbers && state.settings.ownNumber.isBlank() ->
            "Add your number to finish lookalike local blocking."
        state.settings.blockNeighborSpoofNumbers ->
            "Saved only on this phone for lookalike local blocking."
        else ->
            "Optional. Saved only on this phone to spot lookalike local calls."
    }
