package com.redwooddigital.callshield.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.components.StatusHero

@Composable
fun HomeScreen(
    state: CallShieldUiState,
    actions: CallShieldActions,
    onOpenSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StatusHero(
            isProtected = state.roleIsHeld,
            blockedCount = state.blockedCount,
            supportingText = if (state.roleIsHeld) {
                "CallShield is screening calls in this profile. Set it up in each profile where you answer calls."
            } else {
                "Turn on call screening in this profile to start blocking unwanted calls."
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
                subtitle = "Screening is granted separately in each Android profile.",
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
            StatRow(
                icon = Icons.Filled.Clear,
                label = "Blocked numbers",
                value = state.blockedEntries.size.toString(),
            )
            StatRow(
                icon = Icons.Filled.Warning,
                label = "Spam rules active",
                value = activeSpamRuleCount(state).toString(),
            )
            StatRow(
                icon = Icons.AutoMirrored.Filled.List,
                label = "Screened calls logged",
                value = state.screenedCalls.size.toString(),
            )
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
            .padding(vertical = 8.dp),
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
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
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
