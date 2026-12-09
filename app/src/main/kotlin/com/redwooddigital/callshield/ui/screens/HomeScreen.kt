package com.redwooddigital.callshield.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.BlockedCallChartData
import com.redwooddigital.callshield.data.BlockedCallStats
import com.redwooddigital.callshield.data.BlockedCaller
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.SpamProtectionSummaryPolicy
import com.redwooddigital.callshield.ui.components.BlockedCallsChart
import com.redwooddigital.callshield.ui.components.EmptyState
import com.redwooddigital.callshield.ui.components.ScreenScaffold
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.components.ShieldCheckIllustration
import com.redwooddigital.callshield.ui.components.StatusHero
import com.redwooddigital.callshield.ui.theme.CallShieldMotionScheme
import com.redwooddigital.callshield.ui.theme.CallShieldTheme
import kotlinx.coroutines.delay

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
                "CallShield is checking your incoming calls before they ring."
            } else {
                "Turn on CallShield to start blocking unwanted calls."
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
                subtitle = "CallShield needs permission to screen your calls.",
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

        ProtectionDashboard(state = state)
    }
}

@Composable
private fun ProtectionDashboard(state: CallShieldUiState) {
    val stats = remember(state.statsCalls) {
        BlockedCallStats.from(
            entries = state.statsCalls,
            nowEpochMillis = System.currentTimeMillis(),
            zoneId = java.time.ZoneId.systemDefault(),
            topLimit = 3,
            dayCount = 7,
        )
    }

    val motion = CallShieldTheme.motion
    val chartData = remember(stats.recentDays) { BlockedCallChartData.from(stats.recentDays) }

    SectionCard(
        title = "Protection dashboard",
        subtitle = "Recent blocking activity from your call history.",
        icon = Icons.Filled.Phone,
    ) {
        if (stats.totalBlocked == 0) {
            EmptyState(
                icon = Icons.Filled.Phone,
                title = "No blocked calls yet",
                message = "When CallShield stops a caller, your protection stats will build here.",
                illustration = { ShieldCheckIllustration() },
            )
            return@SectionCard
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardMetric(
                label = "7 days",
                value = stats.blockedThisWeek.toString(),
                modifier = Modifier.weight(1f),
            )
            DashboardMetric(
                label = "30 days",
                value = stats.blockedThisMonth.toString(),
                modifier = Modifier.weight(1f),
            )
            DashboardMetric(
                label = "All time",
                value = stats.totalBlocked.toString(),
                modifier = Modifier.weight(1f),
            )
        }

        BlockedTrend(
            stats = stats,
            chartData = chartData,
            reduceMotion = !motion.animationsEnabled,
            modifier = Modifier.padding(top = 20.dp),
        )

        if (stats.topOffenders.isNotEmpty()) {
            val topCount = stats.topOffenders.first().blockedCount.coerceAtLeast(1)
            Text(
                text = "Top blocked callers",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 22.dp, bottom = 12.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stats.topOffenders.forEachIndexed { index, caller ->
                    TopOffenderCard(
                        rank = index + 1,
                        caller = caller,
                        shareOfTop = caller.blockedCount.toFloat() / topCount,
                        index = index,
                        motion = motion,
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockedTrend(
    stats: BlockedCallStats,
    chartData: BlockedCallChartData,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Last 7 days",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (chartData.peak > 0) {
                Text(
                    text = "Peak ${chartData.peak}/day",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        BlockedCallsChart(
            data = chartData,
            reduceMotion = reduceMotion,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            stats.recentDays.forEachIndexed { index, _ ->
                Text(
                    text = if (index == stats.recentDays.lastIndex) {
                        "Today"
                    } else {
                        "-${stats.recentDays.lastIndex - index}d"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DashboardMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TopOffenderCard(
    rank: Int,
    caller: BlockedCaller,
    shareOfTop: Float,
    index: Int,
    motion: CallShieldMotionScheme,
) {
    // Staggered entrance: each card eases up + fades in just after the one above.
    val entrance = remember(caller, motion.animationsEnabled) {
        Animatable(if (motion.animationsEnabled) 0f else 1f)
    }
    LaunchedEffect(caller, motion.animationsEnabled) {
        if (motion.animationsEnabled) {
            entrance.snapTo(0f)
            delay(motion.staggerDelayMillis(index))
            entrance.animateTo(
                1f,
                tween(durationMillis = motion.emphasizedMillis, easing = motion.standardEasing),
            )
        }
    }
    // The share bar grows from empty to its proportion of the worst offender.
    val barTarget = shareOfTop.coerceIn(0f, 1f)
    val barFill by animateFloatAsState(
        targetValue = if (motion.animationsEnabled) barTarget * entrance.value else barTarget,
        animationSpec = tween(durationMillis = motion.emphasizedMillis, easing = motion.standardEasing),
        label = "offenderBar",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = entrance.value
                translationY = (1f - entrance.value) * 16.dp.toPx()
            },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (rank == 1) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (rank == 1) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Text(
                    text = caller.number,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .weight(1f),
                )
                Text(
                    text = "${caller.blockedCount}x",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            // Relative-frequency track: a quick read of who is worst at a glance.
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFill)
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.primary),
                )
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
    return SpamProtectionSummaryPolicy.activeRuleCount(
        autoBlockFailedVerification = state.settings.autoBlockFailedVerification,
        blockWithheldNumbers = state.settings.blockWithheldNumbers,
        blockNeighborSpoofNumbers = state.settings.blockNeighborSpoofNumbers,
        quietHoursSchedule = state.settings.quietHoursSchedule,
        blockedPrefixCount = state.blockedPrefixEntries.size,
        allowedPrefixCount = state.allowedPrefixEntries.size,
        blockInternationalCalls = state.settings.blockInternationalCalls,
    )
}
