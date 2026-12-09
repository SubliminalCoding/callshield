package com.redwooddigital.callshield.ui

import com.redwooddigital.callshield.data.ScreenedCallLogEntry
import com.redwooddigital.callshield.data.StoredNumberEntry
import com.redwooddigital.callshield.role.ScreeningRoleUi
import com.redwooddigital.callshield.screening.BlockedCallAction
import com.redwooddigital.callshield.screening.CallHandlingSettings
import com.redwooddigital.callshield.screening.QuietHoursSchedule
import com.redwooddigital.callshield.screening.ScreeningRuleSets

/**
 * Immutable snapshot of everything the Compose UI renders. The Activity owns the
 * repositories and rebuilds this off the database executor; the composables stay
 * stateless and just read it.
 */
data class CallShieldUiState(
    val role: ScreeningRoleUi,
    val roleIsHeld: Boolean,
    val settings: CallHandlingSettings,
    val blockedEntries: List<StoredNumberEntry> = emptyList(),
    val allowedEntries: List<StoredNumberEntry> = emptyList(),
    val blockedPrefixEntries: List<StoredNumberEntry> = emptyList(),
    val allowedPrefixEntries: List<StoredNumberEntry> = emptyList(),
    val screenedCalls: List<ScreenedCallLogEntry> = emptyList(),
    val statsCalls: List<ScreenedCallLogEntry> = emptyList(),
    val blockedCount: Int = 0,
    val blockWinHapticsEnabled: Boolean = true,
    val blockWinMoment: BlockWinMoment? = null,
    val editingNumber: StoredNumberEntry? = null,
    val editingAllowedNumber: StoredNumberEntry? = null,
    val editingPrefix: StoredNumberEntry? = null,
    val showOnboarding: Boolean = false,
    val communityBlocklistCount: Int = 0,
    val communitySourceUrl: String = "",
    val contactsOnlyMode: Boolean = false,
    /** Calling code guessed from the SIM/network, shown when the user hasn't set one. */
    val detectedCountryCode: String = "",
    val diagnostics: DiagnosticsUiState = DiagnosticsUiState(),
)

data class DiagnosticsUiState(
    val readContactsGranted: Boolean = false,
    val postNotificationsGranted: Boolean = true,
    val blocklistCountLoaded: Boolean = false,
    val totalStoredRuleCount: Int = 0,
    val ruleSummary: String = "Loading rules...",
    val ruleSets: ScreeningRuleSets = ScreeningRuleSets.EMPTY,
    val batteryOptimizationExempt: Boolean = true,
    val shouldPromptBatteryOptimization: Boolean = false,
)

data class CallShieldMessage(
    val id: Long,
    val text: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

/**
 * The actions the UI can invoke. Each performs its work (DB write / role request)
 * and the Activity pushes a fresh [CallShieldUiState] back when it completes.
 */
class CallShieldActions(
    val onRequestRole: () -> Unit,
    val onSubmitBlockedNumber: (String) -> Unit,
    val onSubmitBlockedNumberWithLabel: (String, String?) -> Unit,
    val onSubmitAllowedNumberWithLabel: (String, String?) -> Unit,
    val onPickBlockedContact: () -> Unit,
    val onBlockScreenedCall: (ScreenedCallLogEntry) -> Unit,
    val onAllowScreenedCall: (ScreenedCallLogEntry) -> Unit,
    val onFinishOnboarding: () -> Unit,
    val onStartEditBlocked: (StoredNumberEntry) -> Unit,
    val onStartEditAllowed: (StoredNumberEntry) -> Unit,
    val onStartEditPrefix: (StoredNumberEntry) -> Unit,
    val onCancelEdit: () -> Unit,
    val onRemoveBlocked: (StoredNumberEntry) -> Unit,
    val onRemoveAllowed: (StoredNumberEntry) -> Unit,
    val onToggleFailedVerification: (Boolean) -> Unit,
    val onToggleWithheld: (Boolean) -> Unit,
    val onToggleNeighborSpoof: (Boolean) -> Unit,
    val onToggleContactsOnly: (Boolean) -> Unit,
    val onToggleRepeatCallers: (Boolean) -> Unit,
    val onToggleInternational: (Boolean) -> Unit,
    val onSaveHomeCountryCode: (String) -> Unit,
    val onSaveOwnNumber: (String) -> Unit,
    val onToggleBlockedCallAlerts: (Boolean) -> Unit,
    val onSetBlockedCallAction: (BlockedCallAction) -> Unit,
    val onToggleSkipBlockedCallLog: (Boolean) -> Unit,
    val onToggleSkipBlockedCallNotification: (Boolean) -> Unit,
    val onToggleBlockWinHaptics: (Boolean) -> Unit,
    val onRequestContactsForScreening: () -> Unit,
    val onRequestNotificationsPermission: () -> Unit,
    val onRequestBatteryOptimizationExemption: () -> Unit,
    val onRefreshState: () -> Unit,
    val onAddBlockedPrefix: (String) -> Unit,
    val onAddAllowedPrefix: (String) -> Unit,
    val onRemovePrefix: (StoredNumberEntry) -> Unit,
    val onSaveQuietHoursSchedule: (QuietHoursSchedule) -> Unit,
    val onImportCommunityBlocklist: () -> Unit,
    val onClearCommunityBlocklist: () -> Unit,
    val onSaveCommunitySourceUrl: (String) -> Unit,
    val onClearCommunitySourceUrl: () -> Unit,
    val onRefreshCommunityBlocklist: () -> Unit,
)
