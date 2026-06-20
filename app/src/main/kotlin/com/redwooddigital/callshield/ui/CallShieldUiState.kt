package com.redwooddigital.callshield.ui

import com.redwooddigital.callshield.data.ScreenedCallLogEntry
import com.redwooddigital.callshield.data.StoredNumberEntry
import com.redwooddigital.callshield.role.ScreeningRoleUi
import com.redwooddigital.callshield.screening.CallHandlingSettings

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
    val editingNumber: StoredNumberEntry? = null,
    val showOnboarding: Boolean = false,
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
    val onPickBlockedContact: () -> Unit,
    val onBlockScreenedCall: (ScreenedCallLogEntry) -> Unit,
    val onAllowScreenedCall: (ScreenedCallLogEntry) -> Unit,
    val onFinishOnboarding: () -> Unit,
    val onStartEditBlocked: (StoredNumberEntry) -> Unit,
    val onCancelEdit: () -> Unit,
    val onRemoveBlocked: (StoredNumberEntry) -> Unit,
    val onToggleFailedVerification: (Boolean) -> Unit,
    val onToggleWithheld: (Boolean) -> Unit,
    val onToggleNeighborSpoof: (Boolean) -> Unit,
    val onSaveOwnNumber: (String) -> Unit,
    val onToggleBlockedCallAlerts: (Boolean) -> Unit,
    val onAddBlockedPrefix: (String) -> Unit,
    val onAddAllowedPrefix: (String) -> Unit,
    val onRemovePrefix: (StoredNumberEntry) -> Unit,
)
