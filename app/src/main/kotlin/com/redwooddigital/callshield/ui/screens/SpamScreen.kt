package com.redwooddigital.callshield.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.StoredNumberInput
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.components.EmptyState
import com.redwooddigital.callshield.ui.components.NumberEntryField
import com.redwooddigital.callshield.ui.components.NumberRow
import com.redwooddigital.callshield.ui.components.PrimaryButton
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.components.ToggleCard

@Composable
fun SpamScreen(
    state: CallShieldUiState,
    actions: CallShieldActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard(
            title = "Spam rules",
            subtitle = "Automatically turn away likely-spam calls.",
            icon = Icons.Filled.Warning,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ToggleCard(
                    title = "Block failed verification",
                    description = "Reject calls the carrier couldn't verify (likely spoofed).",
                    checked = state.settings.autoBlockFailedVerification,
                    onCheckedChange = actions.onToggleFailedVerification,
                )
                ToggleCard(
                    title = "Block withheld numbers",
                    description = "Reject calls that hide their number.",
                    checked = state.settings.blockWithheldNumbers,
                    onCheckedChange = actions.onToggleWithheld,
                )
                ToggleCard(
                    title = "Block neighbor spoofing",
                    description = "Reject calls faking your own area code and prefix.",
                    checked = state.settings.blockNeighborSpoofNumbers,
                    onCheckedChange = actions.onToggleNeighborSpoof,
                )
            }
        }

        OwnNumberCard(state, actions)

        SectionCard(
            title = "Blocked prefixes",
            subtitle = "Turn away whole ranges, e.g. a country or area code.",
            icon = Icons.Filled.Lock,
        ) {
            NumberEntryField(
                label = "Blocked prefix",
                placeholder = "+44",
                buttonText = "Add blocked prefix",
                onSubmit = actions.onAddBlockedPrefix,
            )
            PrefixList(state.blockedPrefixEntries, actions, "No blocked prefixes yet.")
        }

        SectionCard(
            title = "Allowed prefixes",
            subtitle = "Always let these ranges through, even if a broader rule blocks them.",
            icon = Icons.Filled.Lock,
        ) {
            NumberEntryField(
                label = "Allowed prefix",
                placeholder = "+44 20",
                buttonText = "Add allowed prefix",
                onSubmit = actions.onAddAllowedPrefix,
            )
            PrefixList(state.allowedPrefixEntries, actions, "No allowed prefixes yet.")
        }
    }
}

@Composable
private fun PrefixList(
    entries: List<com.redwooddigital.callshield.data.StoredNumberEntry>,
    actions: CallShieldActions,
    emptyMessage: String,
) {
    if (entries.isEmpty()) {
        Text(
            text = emptyMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        subtitle = "Used for neighbor-spoof detection. Optional.",
        icon = Icons.Filled.Person,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; error = null },
            label = { Text("Your phone number") },
            placeholder = { Text("+1 555 123 4567") },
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
                    val raw = text.trim()
                    if (raw.isNotBlank() && StoredNumberInput.normalizedOrNull(raw) == null) {
                        error = "Enter a phone number like +1 555 123 4567"
                        return@PrimaryButton
                    }
                    error = null
                    actions.onSaveOwnNumber(raw)
                },
            )
        }
    }
}
