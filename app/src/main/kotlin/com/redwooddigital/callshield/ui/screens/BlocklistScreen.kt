package com.redwooddigital.callshield.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.ScreenedCallLogEntry
import com.redwooddigital.callshield.data.StoredNumberEntry
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.components.EmptyState
import com.redwooddigital.callshield.ui.components.NumberEntryField
import com.redwooddigital.callshield.ui.components.NumberRow
import com.redwooddigital.callshield.ui.components.PrimaryButton
import com.redwooddigital.callshield.ui.components.SectionCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlocklistScreen(
    state: CallShieldUiState,
    actions: CallShieldActions,
    modifier: Modifier = Modifier,
) {
    val editing = state.editingNumber
    val blockedNumbers = remember(state.blockedEntries) {
        state.blockedEntries.map { it.normalizedNumber }.toSet()
    }
    val recentBlockableCalls = remember(state.screenedCalls, blockedNumbers) {
        state.screenedCalls
            .filter { it.normalizedNumber != null && it.normalizedNumber !in blockedNumbers }
            .take(3)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard(
            title = if (editing != null) "Edit blocked number" else "Block a number",
            subtitle = "Paste, type, or pick a contact. If Contact Scopes show no contacts, paste or type still works.",
            icon = Icons.Filled.Clear,
        ) {
            NumberEntryField(
                label = "Phone number",
                placeholder = "+1 555 123 4567",
                buttonText = if (editing != null) "Save" else "Add to blocklist",
                onSubmit = actions.onSubmitBlockedNumber,
                initialValue = editing?.let { it.displayNumber.ifBlank { it.normalizedNumber } } ?: "",
                resetKey = editing?.normalizedNumber ?: "new",
                secondaryButtonText = if (editing != null) "Cancel" else null,
                onSecondary = if (editing != null) actions.onCancelEdit else null,
                allowPaste = true,
                onPickContact = if (editing == null) actions.onPickBlockedContact else null,
            )
        }

        if (recentBlockableCalls.isNotEmpty()) {
            SectionCard(
                title = "Block from recent calls",
                subtitle = "One tap adds a screened caller to the blocklist.",
                icon = Icons.Filled.Phone,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recentBlockableCalls.forEach { entry ->
                        RecentCallBlockRow(
                            entry = entry,
                            onBlock = {
                                actions.onSubmitBlockedNumber(
                                    entry.normalizedNumber ?: entry.rawNumber.orEmpty(),
                                )
                            },
                        )
                    }
                }
            }
        }

        SectionCard(
            title = "Blocked numbers",
            subtitle = numberCountLabel(state.blockedEntries.size),
        ) {
            if (state.blockedEntries.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.Clear,
                    title = "No blocked numbers yet",
                    message = "Add a number above and CallShield will stop its calls before they ring.",
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.blockedEntries.forEach { entry ->
                        SwipeToRemoveNumberRow(
                            entry = entry,
                            onEdit = { actions.onStartEditBlocked(entry) },
                            onRemove = { actions.onRemoveBlocked(entry) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToRemoveNumberRow(
    entry: StoredNumberEntry,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    val number = entry.displayNumber.ifBlank { entry.normalizedNumber }
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled) {
                onRemove()
                true
            } else {
                false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = Modifier.semantics {
            customActions = listOf(
                CustomAccessibilityAction("Remove $number") {
                    onRemove()
                    true
                },
            )
        },
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Remove $number",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
    ) {
        NumberRow(
            number = number,
            secondary = entry.normalizedNumber.takeIf { it != entry.displayNumber },
            onEdit = onEdit,
            onRemove = onRemove,
        )
    }
}

@Composable
private fun RecentCallBlockRow(
    entry: ScreenedCallLogEntry,
    onBlock: () -> Unit,
) {
    val number = entry.rawNumber ?: entry.normalizedNumber ?: "Unknown number"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = recentCallCopy(entry.decision),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PrimaryButton(
                text = "Block",
                onClick = onBlock,
            )
        }
    }
}

private fun numberCountLabel(count: Int): String =
    when (count) {
        0 -> "Nothing blocked yet"
        1 -> "1 number blocked"
        else -> "$count numbers blocked"
    }

private fun recentCallCopy(decision: String): String =
    when (decision) {
        com.redwooddigital.callshield.screening.ScreenedCallLogPolicy.DECISION_ALLOWED ->
            "CallShield let this call ring."
        com.redwooddigital.callshield.screening.ScreenedCallLogPolicy.DECISION_REJECTED ->
            "CallShield blocked this call."
        com.redwooddigital.callshield.screening.ScreenedCallLogPolicy.DECISION_SILENCED ->
            "CallShield let this call ring quietly."
        else -> "CallShield handled this call."
    }
