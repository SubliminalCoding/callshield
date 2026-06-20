package com.redwooddigital.callshield.ui.screens

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.components.ScreenScaffold
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.components.StatusHero

@Composable
fun HomeScreen(
    state: CallShieldUiState,
    actions: CallShieldActions,
    onOpenSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(modifier = modifier) {
        StatusHero(
            isProtected = state.roleIsHeld,
            blockedCount = state.blockedCount,
            supportingText = if (state.roleIsHeld) {
                "CallShield is checking calls in this profile. Turn it on in each profile where you answer calls."
            } else {
                "Turn on CallShield in this profile to start blocking unwanted calls."
            },
            actionText = if (state.roleIsHeld) {
                null
            } else if (state.role.actionEnabled) {
                state.role.actionText
            } else {
                "Open setup"
            },
            actionEnabled = true,
            onAction = if (state.roleIsHeld) {
                null
            } else {
                { if (state.role.actionEnabled) actions.onRequestRole() else onOpenSetup() }
            },
        )

        if (!state.roleIsHeld) {
            SectionCard(
                title = "Why setup matters",
                subtitle = "Each Android profile has its own call protection.",
                icon = Icons.Filled.Warning,
            ) {
                Text(
                    text = state.role.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionCard(
            title = "At a glance",
            icon = Icons.AutoMirrored.Filled.List,
        ) {
            val stats = listOf(
                Triple(Icons.Filled.Clear, "Blocked numbers", state.blockedEntries.size.toString()),
                Triple(Icons.Filled.Warning, "Spam protections on", activeSpamRuleCount(state).toString()),
                Triple(Icons.AutoMirrored.Filled.List, "Calls handled", state.screenedCalls.size.toString()),
            )
            stats.forEachIndexed { index, (icon, label, value) ->
                StatRow(icon = icon, label = label, value = value)
                if (index < stats.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(start = 36.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .padding(vertical = 10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding(start = 12.dp)
                .weight(1f),
        )
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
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
