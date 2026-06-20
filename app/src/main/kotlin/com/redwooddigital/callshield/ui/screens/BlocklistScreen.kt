package com.redwooddigital.callshield.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.components.EmptyState
import com.redwooddigital.callshield.ui.components.NumberEntryField
import com.redwooddigital.callshield.ui.components.NumberRow
import com.redwooddigital.callshield.ui.components.SectionCard

@Composable
fun BlocklistScreen(
    state: CallShieldUiState,
    actions: CallShieldActions,
    modifier: Modifier = Modifier,
) {
    val editing = state.editingNumber
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard(
            title = if (editing != null) "Edit blocked number" else "Block a number",
            subtitle = "We'll reject calls from numbers on this list.",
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
            )
        }

        SectionCard(
            title = "Blocked numbers",
            subtitle = numberCountLabel(state.blockedEntries.size),
        ) {
            if (state.blockedEntries.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.Clear,
                    title = "No blocked numbers yet",
                    message = "Add a number above and CallShield will turn away its calls.",
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.blockedEntries.forEach { entry ->
                        NumberRow(
                            number = entry.displayNumber.ifBlank { entry.normalizedNumber },
                            secondary = entry.normalizedNumber.takeIf { it != entry.displayNumber },
                            onEdit = { actions.onStartEditBlocked(entry) },
                            onRemove = { actions.onRemoveBlocked(entry) },
                        )
                    }
                }
            }
        }
    }
}

private fun numberCountLabel(count: Int): String =
    when (count) {
        0 -> "Nothing blocked yet"
        1 -> "1 number blocked"
        else -> "$count numbers blocked"
    }
