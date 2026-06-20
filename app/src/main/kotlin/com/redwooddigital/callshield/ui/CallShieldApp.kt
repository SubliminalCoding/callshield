package com.redwooddigital.callshield.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.redwooddigital.callshield.ui.screens.BlocklistScreen
import com.redwooddigital.callshield.ui.screens.CallLogScreen
import com.redwooddigital.callshield.ui.screens.DiagnosticsScreen
import com.redwooddigital.callshield.ui.screens.HomeScreen
import com.redwooddigital.callshield.ui.screens.OnboardingScreen
import com.redwooddigital.callshield.ui.screens.SetupScreen
import com.redwooddigital.callshield.ui.screens.SpamScreen
import com.redwooddigital.callshield.ui.theme.CallShieldTheme

private enum class Destination(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    BLOCKLIST("Blocklist", Icons.Filled.Clear),
    SPAM("Spam", Icons.Filled.Warning),
    CALL_LOG("Call log", Icons.Filled.Phone),
    DIAGNOSTICS("Check", Icons.Filled.Info),
    SETUP("Setup", Icons.Filled.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallShieldApp(
    state: CallShieldUiState,
    actions: CallShieldActions,
    message: CallShieldMessage?,
    onMessageShown: () -> Unit,
) {
    CallShieldTheme {
        if (state.showOnboarding) {
            OnboardingScreen(
                state = state,
                actions = actions,
                modifier = Modifier.fillMaxSize(),
            )
            return@CallShieldTheme
        }

        var current by rememberSaveable { mutableStateOf(Destination.HOME) }
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(message?.id) {
            if (message != null) {
                val result = snackbarHostState.showSnackbar(
                    message = message.text,
                    actionLabel = message.actionLabel,
                    withDismissAction = message.actionLabel != null,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    message.onAction?.invoke()
                }
                onMessageShown()
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (current == Destination.HOME) "CallShield" else current.label,
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            },
            bottomBar = {
                NavigationBar {
                    Destination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = current == destination,
                            onClick = { current = destination },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = null,
                                )
                            },
                            label = { Text(destination.label) },
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
        ) { innerPadding ->
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    val incomingOffset: (Int) -> Int = { width ->
                        if (forward) width / 10 else -width / 10
                    }
                    val outgoingOffset: (Int) -> Int = { width ->
                        if (forward) -width / 16 else width / 16
                    }
                    (
                        fadeIn(animationSpec = tween(160)) +
                            slideInHorizontally(animationSpec = tween(180), initialOffsetX = incomingOffset)
                        ) togetherWith (
                        fadeOut(animationSpec = tween(110)) +
                            slideOutHorizontally(animationSpec = tween(110), targetOffsetX = outgoingOffset)
                        )
                },
                label = "screen transition",
            ) { destination ->
                when (destination) {
                    Destination.HOME -> HomeScreen(
                        state = state,
                        actions = actions,
                        onOpenSetup = { current = Destination.SETUP },
                        modifier = contentModifier,
                    )
                    Destination.BLOCKLIST -> BlocklistScreen(state, actions, contentModifier)
                    Destination.SPAM -> SpamScreen(state, actions, contentModifier)
                    Destination.CALL_LOG -> CallLogScreen(state, actions, contentModifier)
                    Destination.DIAGNOSTICS -> DiagnosticsScreen(state, actions, contentModifier)
                    Destination.SETUP -> SetupScreen(state, actions, contentModifier)
                }
            }
        }

        // When the user taps "edit" on a blocked number from elsewhere, jump to the
        // Blocklist tab so the prefilled editor is visible.
        LaunchedEffect(state.editingNumber?.normalizedNumber) {
            if (state.editingNumber != null && current != Destination.BLOCKLIST) {
                current = Destination.BLOCKLIST
            }
        }
    }
}
