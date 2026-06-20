package com.redwooddigital.callshield.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.ScreenedCallLogEntry
import com.redwooddigital.callshield.data.StoredNumberInput
import com.redwooddigital.callshield.ui.BlockWinMoment
import com.redwooddigital.callshield.ui.BlockWinMomentTrigger
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.components.BlockWinMomentOverlay
import com.redwooddigital.callshield.ui.components.EmptyCallLogIllustration
import com.redwooddigital.callshield.ui.components.EmptyState
import com.redwooddigital.callshield.ui.components.PrimaryButton
import com.redwooddigital.callshield.ui.components.ScreenScaffold
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.components.SecondaryButton
import com.redwooddigital.callshield.ui.theme.CallShieldTheme
import com.redwooddigital.callshield.ui.theme.expandFadeTransform
import java.text.DateFormat
import java.util.Date

@Composable
fun CallLogScreen(
    state: CallShieldUiState,
    actions: CallShieldActions,
    modifier: Modifier = Modifier,
) {
    val motion = CallShieldTheme.motion
    var nextWinMomentId by remember { mutableStateOf(0L) }
    var winMoment by remember { mutableStateOf<BlockWinMoment?>(null) }
    fun celebrateBlock() {
        nextWinMomentId += 1
        winMoment = BlockWinMoment(id = nextWinMomentId, trigger = BlockWinMomentTrigger.RECENT_CALL_BLOCKED)
    }
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    val blockedNumbers = remember(state.blockedEntries) {
        state.blockedEntries.map { it.normalizedNumber }.toSet()
    }
    val allowedNumbers = remember(state.allowedEntries) {
        state.allowedEntries.map { it.normalizedNumber }.toSet()
    }
    val labelsByNumber = remember(state.blockedEntries, state.allowedEntries) {
        (state.blockedEntries + state.allowedEntries)
            .mapNotNull { entry ->
                entry.label
                    ?.takeIf { it.isNotBlank() }
                    ?.let { entry.normalizedNumber to it }
            }
            .toMap()
    }
    Box(modifier = modifier) {
        ScreenScaffold(modifier = Modifier.fillMaxSize()) {
        SectionCard(
            title = "Recent calls",
            subtitle = if (state.screenedCalls.isEmpty()) {
                "Waiting for the first handled call"
            } else {
                "Latest ${state.screenedCalls.size} call${if (state.screenedCalls.size == 1) "" else "s"}"
            },
            icon = Icons.Filled.Phone,
        ) {
            AnimatedContent(
                targetState = state.screenedCalls.isEmpty(),
                transitionSpec = {
                    motion.expandFadeTransform()
                },
                label = "call log state",
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyState(
                        icon = Icons.Filled.Phone,
                        title = "No calls handled yet",
                        message = "When CallShield checks an incoming call, it will appear here.",
                        illustration = { EmptyCallLogIllustration() },
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.screenedCalls.forEach { entry ->
                            CallLogRow(
                                entry = entry,
                                timestamp = formatter.format(Date(entry.screenedAtEpochMillis)),
                                isBlocked = entry.normalizedNumber in blockedNumbers,
                                isAllowed = entry.normalizedNumber in allowedNumbers,
                                savedLabel = entry.normalizedNumber?.let(labelsByNumber::get),
                                onBlock = {
                                    actions.onBlockScreenedCall(entry)
                                    celebrateBlock()
                                },
                                onAllow = { actions.onAllowScreenedCall(entry) },
                            )
                        }
                    }
                }
            }
        }
        }
        BlockWinMomentOverlay(
            moment = winMoment,
            hapticsEnabled = state.blockWinHapticsEnabled,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp, start = 16.dp, end = 16.dp),
        )
    }
}

@Composable
private fun CallLogRow(
    entry: ScreenedCallLogEntry,
    timestamp: String,
    isBlocked: Boolean,
    isAllowed: Boolean,
    savedLabel: String?,
    onBlock: () -> Unit,
    onAllow: () -> Unit,
) {
    val blockedByCallShield = entry.decision != com.redwooddigital.callshield.screening.ScreenedCallLogPolicy.DECISION_ALLOWED
    val savable = entry.normalizedNumber?.let { StoredNumberInput.normalizedOrNull(it) != null } == true
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 104.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = if (blockedByCallShield) Icons.Filled.Clear else Icons.Filled.CheckCircle,
                    contentDescription = if (blockedByCallShield) "Blocked" else "Allowed",
                    tint = if (blockedByCallShield) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(
                        text = entry.rawNumber ?: entry.normalizedNumber ?: "Unknown number",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CallLogMeta(timestamp = timestamp, decision = decisionLabel(entry))
                    if (!savedLabel.isNullOrBlank()) {
                        Text(
                            text = savedLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                CallDispositionPill(decision = entry.decision)
            }
            if (savable) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SecondaryButton(
                            text = if (isAllowed) "Allowed" else "Allow",
                            onClick = onAllow,
                            enabled = !isAllowed,
                            icon = Icons.Filled.CheckCircle,
                            modifier = Modifier.weight(1f),
                        )
                        PrimaryButton(
                            text = if (isBlocked) "Blocked" else "Block",
                            onClick = onBlock,
                            enabled = !isBlocked,
                            icon = Icons.Filled.Clear,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    val savedMessage = when {
                        isAllowed -> "This number is already on your allow list."
                        isBlocked -> "This number is already on your blocklist."
                        else -> null
                    }
                    if (savedMessage != null) {
                        Text(
                            text = savedMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Text(
                    text = "This caller didn't share a number, so there's nothing to save.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CallLogMeta(timestamp: String, decision: String) {
    Column(
        modifier = Modifier.padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 6.dp),
            )
            Text(
                text = timestamp,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = decision,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CallDispositionPill(decision: String) {
    val (label, containerColor, contentColor) = when (decision) {
        com.redwooddigital.callshield.screening.ScreenedCallLogPolicy.DECISION_ALLOWED ->
            Triple("Rang", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
        com.redwooddigital.callshield.screening.ScreenedCallLogPolicy.DECISION_SILENCED ->
            Triple("Quiet", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        com.redwooddigital.callshield.screening.ScreenedCallLogPolicy.DECISION_REJECTED ->
            Triple("Blocked", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        else ->
            Triple("Handled", MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface)
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = containerColor,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

private fun decisionLabel(entry: ScreenedCallLogEntry): String {
    val decision = when (entry.decision) {
        com.redwooddigital.callshield.screening.ScreenedCallLogPolicy.DECISION_ALLOWED ->
            "CallShield let this call ring"
        com.redwooddigital.callshield.screening.ScreenedCallLogPolicy.DECISION_REJECTED ->
            "CallShield blocked this call"
        com.redwooddigital.callshield.screening.ScreenedCallLogPolicy.DECISION_SILENCED ->
            "CallShield let this call ring quietly"
        else -> "CallShield handled this call"
    }
    return if (entry.rule == com.redwooddigital.callshield.screening.ScreenedCallLogPolicy.RULE_NONE) {
        decision
    } else {
        "$decision - ${ruleLabel(entry.rule)}"
    }
}

private fun ruleLabel(rule: String): String =
    when (rule) {
        com.redwooddigital.callshield.screening.ScreenedCallLogPolicy.RULE_NUMBER_LIST ->
            "blocked number"
        "prefix" -> "area or country code"
        "withheld" -> "hidden caller"
        "neighbor_spoof" -> "lookalike local number"
        "failed_verification" -> "failed caller check"
        "contacts_only" -> "not in contacts"
        else -> rule.replace('_', ' ')
    }
