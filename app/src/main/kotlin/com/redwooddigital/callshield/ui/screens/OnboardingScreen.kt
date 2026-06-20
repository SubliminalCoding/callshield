package com.redwooddigital.callshield.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.components.PrimaryButton
import com.redwooddigital.callshield.ui.components.SecondaryButton
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.components.StatusHero

@Composable
fun OnboardingScreen(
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
        StatusHero(
            isProtected = state.roleIsHeld,
            blockedCount = state.blockedCount,
            headline = "Welcome to CallShield",
            supportingText = if (state.roleIsHeld) {
                "CallShield is ready in this profile. Add numbers and protections whenever you want tighter control."
            } else {
                "Block unwanted callers on this phone, privately and offline, after one Android prompt."
            },
            actionText = if (state.roleIsHeld) "Start using CallShield" else state.role.actionText,
            actionEnabled = state.roleIsHeld || state.role.actionEnabled,
            onAction = {
                if (state.roleIsHeld) {
                    actions.onFinishOnboarding()
                } else {
                    actions.onRequestRole()
                }
            },
        )

        SectionCard(
            title = "What CallShield does",
            subtitle = "CallShield checks incoming calls before they ring.",
            icon = Icons.Filled.Lock,
        ) {
            Text(
                text = "Your blocklist and spam protections stay on this phone. No network is needed for everyday blocking.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard(
            title = "Profiles matter",
            subtitle = "Set it up anywhere you answer calls.",
            icon = Icons.Filled.Person,
        ) {
            Text(
                text = "On GrapheneOS, call protection works only in the profile currently on screen. Install CallShield and turn it on in both owner and secondary profiles if you use both.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard(
            title = if (state.roleIsHeld) "Setup complete" else "Turn on call protection",
            subtitle = if (state.roleIsHeld) "You can start using CallShield now." else "Android will ask you to let CallShield check incoming calls.",
            icon = if (state.roleIsHeld) Icons.Filled.CheckCircle else Icons.Filled.Lock,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryButton(
                    text = if (state.roleIsHeld) "Start using CallShield" else state.role.actionText,
                    onClick = {
                        if (state.roleIsHeld) {
                            actions.onFinishOnboarding()
                        } else {
                            actions.onRequestRole()
                        }
                    },
                    enabled = state.roleIsHeld || state.role.actionEnabled,
                    modifier = Modifier.fillMaxWidth(),
                )
                SecondaryButton(
                    text = "Skip for now",
                    onClick = actions.onFinishOnboarding,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
