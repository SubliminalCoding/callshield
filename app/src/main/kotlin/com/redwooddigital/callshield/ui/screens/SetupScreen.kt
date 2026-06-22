package com.redwooddigital.callshield.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.components.ScreenScaffold
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.components.StatusHero

@Composable
fun SetupScreen(
    state: CallShieldUiState,
    actions: CallShieldActions,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(modifier = modifier) {
        StatusHero(
            isProtected = state.roleIsHeld,
            blockedCount = state.blockedCount,
            headline = state.role.title,
            supportingText = state.role.body,
            actionText = if (!state.roleIsHeld && state.role.actionEnabled) state.role.actionText else null,
            onAction = if (!state.roleIsHeld && state.role.actionEnabled) actions.onRequestRole else null,
        )

        // Only relevant on phones with more than one profile; profileGuidance is
        // empty (and this card hidden) on a typical single-profile phone.
        if (state.role.profileGuidance.isNotEmpty()) {
            SectionCard(
                title = "Profile coverage",
                subtitle = if (state.roleIsHeld) {
                    "This profile is protected while it's the one you're using."
                } else {
                    "Turn on each profile where you answer calls."
                },
                icon = if (state.roleIsHeld) Icons.Filled.CheckCircle else Icons.Filled.Info,
            ) {
                Text(
                    text = state.role.profileGuidance,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        DiagnosticsSection(state = state, actions = actions)

        BackupSection(onImportComplete = actions.onRefreshState)
    }
}
