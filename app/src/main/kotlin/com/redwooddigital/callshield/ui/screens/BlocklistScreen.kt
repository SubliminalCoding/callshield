package com.redwooddigital.callshield.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.ScreenedCallLogEntry
import com.redwooddigital.callshield.data.StoredNumberEntry
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.ScreenedCallLogNumber
import com.redwooddigital.callshield.ui.components.BlockWinMomentOverlay
import com.redwooddigital.callshield.ui.components.EmptyBlocklistIllustration
import com.redwooddigital.callshield.ui.components.EmptyState
import com.redwooddigital.callshield.ui.components.NumberEntryField
import com.redwooddigital.callshield.ui.components.NumberRow
import com.redwooddigital.callshield.ui.components.PrimaryButton
import com.redwooddigital.callshield.ui.components.ScreenScaffold
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.theme.CallShieldTheme
import com.redwooddigital.callshield.ui.theme.expandFadeTransform

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlocklistScreen(
    state: CallShieldUiState,
    actions: CallShieldActions,
    modifier: Modifier = Modifier,
) {
    val motion = CallShieldTheme.motion
    val editing = state.editingNumber
    val editingAllowed = state.editingAllowedNumber
    val blockedNumbers = remember(state.blockedEntries) {
        state.blockedEntries.map { it.normalizedNumber }.toSet()
    }
    val recentBlockableCalls = remember(state.screenedCalls, blockedNumbers) {
        state.screenedCalls
            .filter { entry ->
                ScreenedCallLogNumber.savableValue(entry)
                    ?.let { it !in blockedNumbers }
                    ?: false
            }
            .take(3)
    }
    var labelText by remember(editing?.normalizedNumber) {
        mutableStateOf(editing?.label.orEmpty())
    }
    var allowedLabelText by remember(editingAllowed?.normalizedNumber) {
        mutableStateOf(editingAllowed?.label.orEmpty())
    }

    Box(modifier = modifier) {
        ScreenScaffold(modifier = Modifier.fillMaxSize()) {
        SectionCard(
            title = if (editing != null) "Edit blocked number" else "Block a number",
            subtitle = "Paste, type, or pick a contact. If your contacts look empty, paste or type still works.",
            icon = Icons.Filled.Clear,
        ) {
            OutlinedTextField(
                value = labelText,
                onValueChange = { labelText = it },
                label = { Text("Label or note") },
                placeholder = { Text("Scam - car warranty") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            )
            NumberEntryField(
                label = "Phone number",
                placeholder = "(555) 123-4567",
                buttonText = if (editing != null) "Save number" else "Block this number",
                onSubmit = { raw ->
                    actions.onSubmitBlockedNumberWithLabel(raw, labelText)
                    if (editing == null) {
                        labelText = ""
                    }
                },
                initialValue = editing?.let { it.displayNumber.ifBlank { it.normalizedNumber } } ?: "",
                resetKey = editing?.normalizedNumber ?: "new",
                secondaryButtonText = if (editing != null) "Cancel" else null,
                onSecondary = if (editing != null) actions.onCancelEdit else null,
                allowPaste = true,
                onPickContact = if (editing == null) actions.onPickBlockedContact else null,
            )
        }

        SectionCard(
            title = if (editingAllowed != null) "Edit allowed number" else "Allow a number",
            subtitle = "Trusted callers ring normally unless you explicitly block the same number.",
            icon = Icons.Filled.CheckCircle,
        ) {
            OutlinedTextField(
                value = allowedLabelText,
                onValueChange = { allowedLabelText = it },
                label = { Text("Label or note") },
                placeholder = { Text("Doctor office") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            )
            NumberEntryField(
                label = "Phone number",
                placeholder = "(555) 123-4567",
                buttonText = if (editingAllowed != null) "Save allowed number" else "Allow this number",
                onSubmit = { raw ->
                    actions.onSubmitAllowedNumberWithLabel(raw, allowedLabelText)
                    if (editingAllowed == null) {
                        allowedLabelText = ""
                    }
                },
                initialValue = editingAllowed?.let { it.displayNumber.ifBlank { it.normalizedNumber } } ?: "",
                resetKey = editingAllowed?.normalizedNumber ?: "new-allowed",
                secondaryButtonText = if (editingAllowed != null) "Cancel" else null,
                onSecondary = if (editingAllowed != null) actions.onCancelEdit else null,
                allowPaste = true,
            )
        }

        if (recentBlockableCalls.isNotEmpty()) {
            SectionCard(
                title = "Block from recent calls",
                subtitle = "One tap blocks a caller CallShield has already handled.",
                icon = Icons.Filled.Phone,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recentBlockableCalls.forEach { entry ->
                        RecentCallBlockRow(
                            entry = entry,
	                            onBlock = {
	                                actions.onBlockScreenedCall(entry)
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
            AnimatedContent(
                targetState = state.blockedEntries.isEmpty(),
                transitionSpec = {
                    motion.expandFadeTransform()
                },
                label = "blocked list state",
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyState(
                        icon = Icons.Filled.Clear,
                        title = "No blocked numbers yet",
                        message = "Add a number above and CallShield will stop its calls before they ring.",
                        illustration = { EmptyBlocklistIllustration() },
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

        SectionCard(
            title = "Allowed numbers",
            subtitle = numberCountLabel(
                state.allowedEntries.size,
                zero = "Nothing allowed yet",
                singular = "number allowed",
                plural = "numbers allowed",
            ),
        ) {
            AnimatedContent(
                targetState = state.allowedEntries.isEmpty(),
                transitionSpec = {
                    motion.expandFadeTransform()
                },
                label = "allowed list state",
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyState(
                        icon = Icons.Filled.CheckCircle,
                        title = "No allowed numbers yet",
                        message = "Add trusted callers above when you want them to ring normally.",
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.allowedEntries.forEach { entry ->
                            SwipeToRemoveNumberRow(
                                entry = entry,
                                onEdit = { actions.onStartEditAllowed(entry) },
                                onRemove = { actions.onRemoveAllowed(entry) },
                            )
                        }
                    }
                }
            }
        }
        }
        BlockWinMomentOverlay(
            moment = state.blockWinMoment,
            hapticsEnabled = state.blockWinHapticsEnabled,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp, start = 16.dp, end = 16.dp),
        )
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
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
    ) {
        NumberRow(
            number = number,
            secondary = secondaryLine(entry),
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
        tonalElevation = 1.dp,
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = recentCallCopy(entry.decision),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PrimaryButton(
                text = "Block",
                onClick = onBlock,
                icon = Icons.Filled.Clear,
            )
        }
    }
}

private fun numberCountLabel(
    count: Int,
    zero: String = "Nothing blocked yet",
    singular: String = "number blocked",
    plural: String = "numbers blocked",
): String =
    when (count) {
        0 -> zero
        1 -> "1 $singular"
        else -> "$count $plural"
    }

private fun secondaryLine(entry: StoredNumberEntry): String? =
    listOfNotNull(
        entry.label?.takeIf { it.isNotBlank() },
        entry.normalizedNumber.takeIf { it != entry.displayNumber },
    ).joinToString(" - ").takeIf { it.isNotBlank() }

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
