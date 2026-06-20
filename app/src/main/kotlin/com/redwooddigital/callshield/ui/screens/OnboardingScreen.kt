package com.redwooddigital.callshield.ui.screens

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.components.PrimaryButton
import com.redwooddigital.callshield.ui.components.ScreenScaffold
import com.redwooddigital.callshield.ui.components.SecondaryButton
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.components.ShieldCheckIllustration
import com.redwooddigital.callshield.ui.components.StatusHero
import kotlinx.coroutines.delay

@Composable
fun OnboardingScreen(
    state: CallShieldUiState,
    actions: CallShieldActions,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotion()
    ScreenScaffold(modifier = modifier) {
        // Hero mark: the brand shield assembles itself, then the cards reveal in
        // sequence beneath it for a confident, guided first impression.
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ShieldCheckIllustration(size = 112.dp)
        }

        RevealOnEntry(index = 0, reduceMotion = reduceMotion) {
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
        }

        RevealOnEntry(index = 1, reduceMotion = reduceMotion) {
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
        }

        RevealOnEntry(index = 2, reduceMotion = reduceMotion) {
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
        }

        if (state.diagnostics.shouldPromptBatteryOptimization) {
            RevealOnEntry(index = 3, reduceMotion = reduceMotion) {
                SectionCard(
                    title = "Keep protection awake",
                    subtitle = "Optional, but helpful for reliability.",
                    icon = Icons.Filled.Warning,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Ask Android not to optimize CallShield so the call screener is less likely to be stopped between calls.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SecondaryButton(
                            text = "Allow battery exemption",
                            onClick = actions.onRequestBatteryOptimizationExemption,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        RevealOnEntry(index = 4, reduceMotion = reduceMotion) {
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
                    if (!state.roleIsHeld) {
                        SecondaryButton(
                            text = "Skip for now",
                            onClick = actions.onFinishOnboarding,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Staggered entrance: each child fades up into place just after the one above,
 * giving the first run a guided, sequential-reveal feel. When [reduceMotion] is
 * true the child is shown immediately with no motion.
 */
@Composable
private fun RevealOnEntry(
    index: Int,
    reduceMotion: Boolean,
    content: @Composable () -> Unit,
) {
    val anim = remember(reduceMotion) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            anim.snapTo(0f)
            delay(index * 90L)
            anim.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = anim.value
                translationY = (1f - anim.value) * 24.dp.toPx()
            },
    ) {
        content()
    }
}

/** True when the user has turned system animations off (accessibility). */
@Composable
private fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
}
