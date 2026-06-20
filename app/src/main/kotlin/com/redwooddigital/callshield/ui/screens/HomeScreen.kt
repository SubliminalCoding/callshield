package com.redwooddigital.callshield.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.BlockedCallStats
import com.redwooddigital.callshield.data.BlockedCaller
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.components.EmptyState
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

        ProtectionDashboard(state = state)
    }
}

@Composable
private fun ProtectionDashboard(state: CallShieldUiState) {
    val stats = remember(state.statsCalls) {
        BlockedCallStats.from(
            entries = state.statsCalls,
            nowEpochMillis = System.currentTimeMillis(),
            topLimit = 3,
            dayCount = 7,
        )
    }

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

        RecentBlockedBars(
            stats = stats,
            modifier = Modifier.padding(top = 18.dp),
        )

        if (stats.topOffenders.isNotEmpty()) {
            Text(
                text = "Top blocked callers",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 20.dp, bottom = 10.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stats.topOffenders.forEachIndexed { index, caller ->
                    TopOffenderRow(rank = index + 1, caller = caller)
                }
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
private fun RecentBlockedBars(
    stats: BlockedCallStats,
    modifier: Modifier = Modifier,
) {
    val maxCount = stats.recentDays.maxOf { it.blockedCount }.coerceAtLeast(1)
    Column(modifier = modifier) {
        Text(
            text = "Last 7 days",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 92.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            stats.recentDays.forEachIndexed { index, day ->
                val heightFraction = day.blockedCount.toFloat() / maxCount
                DailyBlockedBar(
                    label = if (index == stats.recentDays.lastIndex) "Today" else "-${stats.recentDays.lastIndex - index}d",
                    count = day.blockedCount,
                    heightFraction = heightFraction,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DailyBlockedBar(
    label: String,
    count: Int,
    heightFraction: Float,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .padding(top = 4.dp, bottom = 6.dp)
                .heightIn(min = 44.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight(heightFraction.coerceIn(0.08f, 1f))
                    .width(18.dp),
                shape = MaterialTheme.shapes.small,
                color = if (count > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ) {}
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun TopOffenderRow(rank: Int, caller: BlockedCaller) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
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
