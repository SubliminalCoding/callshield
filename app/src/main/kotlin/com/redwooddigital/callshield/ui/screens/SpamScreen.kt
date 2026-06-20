package com.redwooddigital.callshield.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.StoredNumberInput
import com.redwooddigital.callshield.screening.QuietHoursPolicy
import com.redwooddigital.callshield.screening.QuietHoursSchedule
import com.redwooddigital.callshield.screening.QuietHoursWindow
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.PhoneNumberEntryFormatter
import com.redwooddigital.callshield.ui.SpamProtectionSummaryPolicy
import com.redwooddigital.callshield.ui.components.EmptyState
import com.redwooddigital.callshield.ui.components.NumberEntryField
import com.redwooddigital.callshield.ui.components.NumberRow
import com.redwooddigital.callshield.ui.components.PrimaryButton
import com.redwooddigital.callshield.ui.components.ScreenScaffold
import com.redwooddigital.callshield.ui.components.SectionCard
import com.redwooddigital.callshield.ui.components.ToggleCard
import java.time.DayOfWeek

@Composable
fun SpamScreen(
    state: CallShieldUiState,
    actions: CallShieldActions,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(modifier = modifier) {
        SectionCard(
            title = "Spam rules",
            subtitle = "Stop suspicious calls before they interrupt you.",
            icon = Icons.Filled.Warning,
            trailing = {
                ActiveRulesPill(activeCount = activeSpamRuleCount(state))
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ToggleCard(
                    title = "Block failed caller checks",
                    description = "Block calls when the phone network says the caller ID failed its check.",
                    checked = state.settings.autoBlockFailedVerification,
                    onCheckedChange = actions.onToggleFailedVerification,
                    icon = Icons.Filled.Warning,
                )
                ToggleCard(
                    title = "Block hidden callers",
                    description = "Block calls that do not show a phone number.",
                    checked = state.settings.blockWithheldNumbers,
                    onCheckedChange = actions.onToggleWithheld,
                    icon = Icons.Filled.Lock,
                )
                ToggleCard(
                    title = "Block lookalike local numbers",
                    description = "Block calls that copy your area code and first three digits.",
                    checked = state.settings.blockNeighborSpoofNumbers,
                    onCheckedChange = actions.onToggleNeighborSpoof,
                    icon = Icons.Filled.Person,
                )
            }
        }

        QuietHoursCard(state, actions)

        SectionCard(
            title = "Blocked-call alerts",
            subtitle = "Know when a call was stopped so you can ignore any voicemail.",
            icon = Icons.Filled.Notifications,
        ) {
            ToggleCard(
                title = "Alert me about blocked calls",
                description = "Show a notification when CallShield blocks a call.",
                checked = state.settings.blockedCallAlertsEnabled,
                onCheckedChange = actions.onToggleBlockedCallAlerts,
                icon = Icons.Filled.Notifications,
            )
        }

        SectionCard(
            title = "Block moments",
            subtitle = "A brief confirmation when you stop a caller.",
            icon = Icons.Filled.CheckCircle,
        ) {
            ToggleCard(
                title = "Use haptic feedback",
                description = "Give a short vibration when you add a caller to the blocklist.",
                checked = state.blockWinHapticsEnabled,
                onCheckedChange = actions.onToggleBlockWinHaptics,
                icon = Icons.Filled.CheckCircle,
            )
        }

        OwnNumberCard(state, actions)

        SectionCard(
            title = "Blocked area and country codes",
            subtitle = "Block a whole country code, area code, or business range.",
            icon = Icons.Filled.Lock,
        ) {
            NumberEntryField(
                label = "Code or range to block",
                placeholder = "+44",
                buttonText = "Block code",
                onSubmit = actions.onAddBlockedPrefix,
                errorText = "Enter an area or country code like +44 or +1 555.",
                formatInput = { it },
                valueForSubmit = { it.trim() },
            )
            PrefixList(
                entries = state.blockedPrefixEntries,
                actions = actions,
                emptyIcon = Icons.Filled.Lock,
                emptyTitle = "No blocked codes yet",
                emptyMessage = "Add a country code, area code, or range above when one keeps bothering you.",
            )
        }

        SectionCard(
            title = "Always allowed codes",
            subtitle = "Let trusted country codes, area codes, or ranges ring normally.",
            icon = Icons.Filled.Lock,
        ) {
            NumberEntryField(
                label = "Code or range to allow",
                placeholder = "+44 20",
                buttonText = "Allow code",
                onSubmit = actions.onAddAllowedPrefix,
                errorText = "Enter an area or country code like +44 or +1 555.",
                formatInput = { it },
                valueForSubmit = { it.trim() },
            )
            PrefixList(
                entries = state.allowedPrefixEntries,
                actions = actions,
                emptyIcon = Icons.Filled.CheckCircle,
                emptyTitle = "No allowed codes yet",
                emptyMessage = "Add a trusted code or range when you want those calls to ring normally.",
            )
        }
    }
}

@Composable
private fun QuietHoursCard(state: CallShieldUiState, actions: CallShieldActions) {
    val schedule = state.settings.quietHoursSchedule
    var startText by remember(schedule.windows.size) { mutableStateOf("22:00") }
    var endText by remember(schedule.windows.size) { mutableStateOf("07:00") }
    var selectedDays by remember(schedule.windows.size) { mutableStateOf(DayOfWeek.values().toSet()) }
    var error by remember(schedule.windows.size) { mutableStateOf<String?>(null) }

    SectionCard(
        title = "Quiet hours",
        subtitle = quietHoursSubtitle(schedule),
        icon = Icons.Filled.Lock,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ToggleCard(
                    title = "Use quiet-hours blocking",
                    description = "Apply a stricter call rule only during the schedule below.",
                    checked = SpamProtectionSummaryPolicy.isQuietHoursActive(schedule),
                    onCheckedChange = { checked ->
                        if (checked && !SpamProtectionSummaryPolicy.canEnableQuietHours(schedule)) {
                            error = "Add at least one window before turning quiet hours on."
                        } else {
                            error = null
                            actions.onSaveQuietHoursSchedule(schedule.copy(enabled = checked))
                        }
                    },
                    icon = Icons.Filled.Lock,
                )

            Text(
                text = "Policy",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            QuietHoursPolicyPicker(schedule = schedule, actions = actions)

            if (schedule.windows.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.Lock,
                    title = "No quiet-hours windows",
                    message = "Add at least one window before turning quiet hours on.",
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    schedule.windows.forEachIndexed { index, window ->
                        QuietHoursWindowRow(
                            window = window,
                            onRemove = {
                                val updatedWindows = schedule.windows.filterIndexed { i, _ -> i != index }
                                actions.onSaveQuietHoursSchedule(
                                    schedule.copy(
                                        enabled = schedule.enabled && updatedWindows.isNotEmpty(),
                                        windows = updatedWindows,
                                    )
                                )
                            },
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = startText,
                    onValueChange = {
                        startText = it
                        error = null
                    },
                    label = { Text("Start") },
                    placeholder = { Text("22:00") },
                    singleLine = true,
                    isError = error != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = endText,
                    onValueChange = {
                        endText = it
                        error = null
                    },
                    label = { Text("End") },
                    placeholder = { Text("07:00") },
                    singleLine = true,
                    isError = error != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f),
                )
            }
            error?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            PrimaryButton(
                text = "Add quiet-hours window",
                onClick = {
                    val start = parseQuietTime(startText)
                    val end = parseQuietTime(endText)
                    if (start == null || end == null) {
                        error = "Use 24-hour time like 22:00 or 07:30."
                        return@PrimaryButton
                    }
                    if (start == end) {
                        error = "Choose different start and end times."
                        return@PrimaryButton
                    }
                    if (selectedDays.isEmpty()) {
                        error = "Choose at least one day."
                        return@PrimaryButton
                    }
                    error = null
                    actions.onSaveQuietHoursSchedule(
                        schedule.copy(
                            windows = schedule.windows +
                                QuietHoursWindow(
                                    days = selectedDays,
                                    startMinuteOfDay = start,
                                    endMinuteOfDay = end,
                                )
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "Days",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            QuietHoursDayRows(
                selectedDays = selectedDays,
                onToggleDay = { day, selected ->
                    selectedDays = if (selected) selectedDays + day else selectedDays - day
                    error = null
                },
            )
        }
    }
}

@Composable
private fun QuietHoursPolicyPicker(schedule: QuietHoursSchedule, actions: CallShieldActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = schedule.policy == QuietHoursPolicy.BLOCK_UNKNOWN_CALLERS,
            onClick = {
                actions.onSaveQuietHoursSchedule(schedule.copy(policy = QuietHoursPolicy.BLOCK_UNKNOWN_CALLERS))
            },
            label = { Text("Non-contacts") },
        )
        FilterChip(
            selected = schedule.policy == QuietHoursPolicy.BLOCK_EVERYONE_EXCEPT_ALLOWLIST,
            onClick = {
                actions.onSaveQuietHoursSchedule(
                    schedule.copy(policy = QuietHoursPolicy.BLOCK_EVERYONE_EXCEPT_ALLOWLIST)
                )
            },
            label = { Text("Allowlist only") },
        )
    }
}

@Composable
private fun QuietHoursWindowRow(window: QuietHoursWindow, onRemove: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            ) {
                Text(
                    text = "${formatQuietTime(window.startMinuteOfDay)}-${formatQuietTime(window.endMinuteOfDay)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = window.days.sortedBy { it.value }.joinToString(", ") { it.shortLabel() },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onRemove) {
                Text("Remove")
            }
        }
    }
}

@Composable
private fun QuietHoursDayRows(
    selectedDays: Set<DayOfWeek>,
    onToggleDay: (DayOfWeek, Boolean) -> Unit,
) {
    val rows = listOf(
        listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY),
        listOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowDays ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowDays.forEach { day ->
                    val selected = day in selectedDays
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleDay(day, !selected) },
                        label = { Text(day.shortLabel()) },
                    )
                }
            }
        }
    }
}

private fun DayOfWeek.shortLabel(): String =
    when (this) {
        DayOfWeek.MONDAY -> "Mon"
        DayOfWeek.TUESDAY -> "Tue"
        DayOfWeek.WEDNESDAY -> "Wed"
        DayOfWeek.THURSDAY -> "Thu"
        DayOfWeek.FRIDAY -> "Fri"
        DayOfWeek.SATURDAY -> "Sat"
        DayOfWeek.SUNDAY -> "Sun"
    }

private fun quietHoursSubtitle(schedule: QuietHoursSchedule): String =
    when {
        !SpamProtectionSummaryPolicy.isQuietHoursActive(schedule) -> "Off"
        schedule.windows.isEmpty() -> "On - no windows"
        schedule.windows.size == 1 -> {
            val window = schedule.windows.first()
            "On - ${formatQuietTime(window.startMinuteOfDay)}-${formatQuietTime(window.endMinuteOfDay)}"
        }
        else -> "On - ${schedule.windows.size} windows"
    }

private fun parseQuietTime(text: String): Int? {
    val parts = text.trim().split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

private fun formatQuietTime(minuteOfDay: Int): String {
    val normalized = minuteOfDay.coerceIn(0, QuietHoursWindow.MINUTES_PER_DAY - 1)
    val hour = normalized / 60
    val minute = normalized % 60
    return hour.toString().padStart(2, '0') + ":" + minute.toString().padStart(2, '0')
}

@Composable
private fun PrefixList(
    entries: List<com.redwooddigital.callshield.data.StoredNumberEntry>,
    actions: CallShieldActions,
    emptyIcon: ImageVector,
    emptyTitle: String,
    emptyMessage: String,
) {
    if (entries.isEmpty()) {
        EmptyState(
            icon = emptyIcon,
            title = emptyTitle,
            message = emptyMessage,
            modifier = Modifier.padding(top = 12.dp),
        )
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 12.dp),
        ) {
            entries.forEach { entry ->
                NumberRow(
                    number = entry.displayNumber.ifBlank { entry.normalizedNumber },
                    onRemove = { actions.onRemovePrefix(entry) },
                )
            }
        }
    }
}

@Composable
private fun OwnNumberCard(state: CallShieldUiState, actions: CallShieldActions) {
    var text by remember(state.settings.ownNumber) {
        val display = PhoneNumberEntryFormatter.formatForEditing(state.settings.ownNumber)
        mutableStateOf(TextFieldValue(display, selection = TextRange(display.length)))
    }
    var error by remember(state.settings.ownNumber) { mutableStateOf<String?>(null) }

    SectionCard(
        title = "Your number",
        subtitle = ownNumberSubtitle(state),
        icon = Icons.Filled.Person,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                val display = PhoneNumberEntryFormatter.formatForEditing(it.text)
                text = TextFieldValue(display, selection = TextRange(display.length))
                error = null
            },
            label = { Text("Your phone number") },
            placeholder = { Text("(555) 123-4567") },
            singleLine = true,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )
        Column(modifier = Modifier.padding(top = 12.dp)) {
            PrimaryButton(
                text = "Save your number",
                onClick = {
                    val raw = PhoneNumberEntryFormatter.valueForSubmit(text.text)
                    if (raw.isNotBlank() && StoredNumberInput.normalizedOrNull(raw) == null) {
                        error = "Enter a phone number like (555) 123-4567. For numbers outside the US, add the country code."
                        return@PrimaryButton
                    }
                    error = null
                    actions.onSaveOwnNumber(raw)
                },
            )
        }
        Text(
            text = if (state.settings.blockNeighborSpoofNumbers) {
                "Lookalike local blocking is on. This number helps CallShield spot callers copying your area code and prefix."
            } else {
                "Lookalike local blocking is off. You can still save this now and turn the rule on later."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun ActiveRulesPill(activeCount: Int) {
    val label = when (activeCount) {
        0 -> "All off"
        1 -> "1 on"
        else -> "$activeCount on"
    }
    val hasActiveRules = activeCount > 0
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (hasActiveRules) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (hasActiveRules) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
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
    )
}

private fun ownNumberSubtitle(state: CallShieldUiState): String =
    when {
        state.settings.blockNeighborSpoofNumbers && state.settings.ownNumber.isBlank() ->
            "Add your number to finish lookalike local blocking."
        state.settings.blockNeighborSpoofNumbers ->
            "Saved only on this phone for lookalike local blocking."
        else ->
            "Optional. Saved only on this phone to spot lookalike local calls."
    }
