package com.redwooddigital.callshield.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.ScreenedCallLogEntry
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.components.EmptyState
import com.redwooddigital.callshield.ui.components.SectionCard
import java.text.DateFormat
import java.util.Date

@Composable
fun CallLogScreen(
    state: CallShieldUiState,
    modifier: Modifier = Modifier,
) {
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard(
            title = "Recent screened calls",
            subtitle = if (state.screenedCalls.isEmpty()) {
                "Nothing screened yet"
            } else {
                "Latest ${state.screenedCalls.size} call${if (state.screenedCalls.size == 1) "" else "s"}"
            },
            icon = Icons.Filled.Phone,
        ) {
            if (state.screenedCalls.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.Phone,
                    title = "No screened calls yet",
                    message = "When CallShield handles an incoming call, you'll see it here.",
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.screenedCalls.forEach { entry ->
                        CallLogRow(entry, formatter.format(Date(entry.screenedAtEpochMillis)))
                    }
                }
            }
        }
    }
}

@Composable
private fun CallLogRow(entry: ScreenedCallLogEntry, timestamp: String) {
    val decision = entry.decision.replace('_', ' ').lowercase()
    val blocked = decision.contains("block") || decision.contains("reject") || decision.contains("disallow")
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Icon(
                imageVector = if (blocked) Icons.Filled.Clear else Icons.Filled.CheckCircle,
                contentDescription = if (blocked) "Blocked" else "Allowed",
                tint = if (blocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
            )
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                Text(
                    text = entry.rawNumber ?: "Unknown number",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "$timestamp · ${entry.decision.replace('_', ' ')} (${entry.rule.replace('_', ' ')})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
