package com.redwooddigital.callshield

import android.app.role.RoleManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.redwooddigital.callshield.data.CallHandlingSettingsRepository
import com.redwooddigital.callshield.data.CallShieldDatabase
import com.redwooddigital.callshield.data.ScreenedCallLogRepository
import com.redwooddigital.callshield.data.StoredNumberEntry
import com.redwooddigital.callshield.data.StoredNumberRepository
import com.redwooddigital.callshield.role.ScreeningRoleOnboarding
import com.redwooddigital.callshield.role.ScreeningRoleState
import com.redwooddigital.callshield.role.ScreeningRoleUi
import com.redwooddigital.callshield.screening.ScreenedCallLogPolicy
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldApp
import com.redwooddigital.callshield.ui.CallShieldUiState
import java.util.concurrent.Executors

/**
 * Compose entry point. The screening role is granted here so CallShield's
 * [com.redwooddigital.callshield.screening.CallShieldScreeningService] can
 * intercept incoming calls in THIS profile.
 *
 * GrapheneOS note: the role is per-profile. To cover both owner and secondary
 * profiles, install CallShield and grant the role in each profile you answer
 * calls from (screening only fires while a profile is foreground).
 *
 * This Activity owns the repositories and the [CallShieldUiState]; the Compose
 * tree (see [CallShieldApp]) stays stateless and renders snapshots. The pure
 * logic/data layer (BlockDecider, repositories) is untouched.
 */
class MainActivity : ComponentActivity() {
    private lateinit var storedNumberRepository: StoredNumberRepository
    private lateinit var callHandlingSettingsRepository: CallHandlingSettingsRepository
    private lateinit var screenedCallLogRepository: ScreenedCallLogRepository

    private val databaseExecutor = Executors.newSingleThreadExecutor()
    private var roleRequestDenied = false
    private var editingBlockedNumber: StoredNumberEntry? = null

    private var uiState by mutableStateOf(initialState())
    private var message by mutableStateOf<String?>(null)

    private lateinit var actions: CallShieldActions

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storedNumberRepository = StoredNumberRepository(
            CallShieldDatabase.getInstance(this).storedNumberDao()
        )
        callHandlingSettingsRepository = CallHandlingSettingsRepository(this)
        screenedCallLogRepository = ScreenedCallLogRepository(
            CallShieldDatabase.getInstance(this).screenedCallLogDao()
        )
        actions = buildActions()

        setContent {
            CallShieldApp(
                state = uiState,
                actions = actions,
                message = message,
                onMessageShown = { message = null },
            )
        }
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (::storedNumberRepository.isInitialized) {
            refresh()
        }
    }

    override fun onDestroy() {
        databaseExecutor.shutdown()
        super.onDestroy()
    }

    @Deprecated("startActivityForResult is sufficient for this minSdk 29 baseline.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_SCREENING_ROLE) {
            roleRequestDenied = !isScreeningRoleHeld()
            refresh()
        }
    }

    private fun buildActions(): CallShieldActions = CallShieldActions(
        onRequestRole = ::requestScreeningRole,
        onSubmitBlockedNumber = ::submitBlockedNumber,
        onStartEditBlocked = { entry ->
            editingBlockedNumber = entry
            refresh()
        },
        onCancelEdit = {
            editingBlockedNumber = null
            refresh()
        },
        onRemoveBlocked = ::removeBlockedNumber,
        onToggleFailedVerification = { checked ->
            callHandlingSettingsRepository.setAutoBlockFailedVerification(checked)
            refresh()
        },
        onToggleWithheld = { checked ->
            callHandlingSettingsRepository.setBlockWithheldNumbers(checked)
            refresh()
        },
        onToggleNeighborSpoof = { checked ->
            callHandlingSettingsRepository.setBlockNeighborSpoofNumbers(checked)
            refresh()
        },
        onSaveOwnNumber = { raw ->
            callHandlingSettingsRepository.setOwnNumber(raw)
            message = if (raw.isBlank()) "Your number cleared." else "Your number saved."
            refresh()
        },
        onAddBlockedPrefix = { raw -> addPrefix(raw, allow = false) },
        onAddAllowedPrefix = { raw -> addPrefix(raw, allow = true) },
        onRemovePrefix = ::removePrefix,
    )

    private fun initialState(): CallShieldUiState {
        val unavailableRole = ScreeningRoleUi(
            title = "CallShield",
            body = "Loading…",
            profileGuidance = "",
            actionText = "Grant role",
            actionEnabled = false,
        )
        return CallShieldUiState(
            role = unavailableRole,
            roleIsHeld = false,
            settings = com.redwooddigital.callshield.screening.CallHandlingSettings(),
        )
    }

    private fun currentRoleUi(): Pair<ScreeningRoleUi, Boolean> {
        val roleManager = getSystemService(RoleManager::class.java)
        val available = roleManager?.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) == true
        val held = roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
        if (held) {
            roleRequestDenied = false
        }
        val state = ScreeningRoleState(
            isAvailable = available,
            isHeld = held,
            requestWasDenied = roleRequestDenied,
        )
        return ScreeningRoleOnboarding.render(state) to held
    }

    private fun refresh() {
        val (roleUi, held) = currentRoleUi()
        val settings = callHandlingSettingsRepository.currentSettings()
        val editing = editingBlockedNumber
        databaseExecutor.execute {
            val blocked = storedNumberRepository.blockedEntries()
            val blockedPrefixes = storedNumberRepository.blockedPrefixEntries()
            val allowedPrefixes = storedNumberRepository.allowedPrefixEntries()
            val log = screenedCallLogRepository.recentEntries(limit = 200)
            val blockedCount = log.count { it.decision in BLOCKED_DECISIONS }
            runOnUiThread {
                uiState = CallShieldUiState(
                    role = roleUi,
                    roleIsHeld = held,
                    settings = settings,
                    blockedEntries = blocked,
                    blockedPrefixEntries = blockedPrefixes,
                    allowedPrefixEntries = allowedPrefixes,
                    screenedCalls = log.take(20),
                    blockedCount = blockedCount,
                    editingNumber = editing,
                )
            }
        }
    }

    private fun requestScreeningRole() {
        val roleManager = getSystemService(RoleManager::class.java) ?: return
        if (!roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            refresh()
            return
        }
        if (roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
            roleRequestDenied = false
            refresh()
            return
        }
        val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
        startActivityForResult(intent, REQUEST_SCREENING_ROLE)
    }

    private fun isScreeningRoleHeld(): Boolean {
        val roleManager = getSystemService(RoleManager::class.java) ?: return false
        return roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }

    private fun submitBlockedNumber(rawNumber: String) {
        val entryBeingEdited = editingBlockedNumber
        databaseExecutor.execute {
            if (entryBeingEdited != null) {
                storedNumberRepository.deleteBlockedEntry(entryBeingEdited)
            }
            val saved = storedNumberRepository.upsertBlockedNumber(rawNumber)
            runOnUiThread {
                editingBlockedNumber = null
                message = if (saved) {
                    if (entryBeingEdited != null) "Blocked number updated." else "Blocked number added."
                } else {
                    "Enter a phone number like +1 555 123 4567."
                }
                refresh()
            }
        }
    }

    private fun removeBlockedNumber(entry: StoredNumberEntry) {
        databaseExecutor.execute {
            storedNumberRepository.deleteBlockedEntry(entry)
            runOnUiThread {
                if (editingBlockedNumber?.normalizedNumber == entry.normalizedNumber) {
                    editingBlockedNumber = null
                }
                message = "Blocked number removed."
                refresh()
            }
        }
    }

    private fun addPrefix(rawPrefix: String, allow: Boolean) {
        databaseExecutor.execute {
            val saved = if (allow) {
                storedNumberRepository.upsertAllowedPrefix(rawPrefix)
            } else {
                storedNumberRepository.upsertBlockedPrefix(rawPrefix)
            }
            runOnUiThread {
                message = when {
                    !saved -> "Enter a prefix like +44 or +1 555."
                    allow -> "Allowed prefix saved."
                    else -> "Blocked prefix saved."
                }
                refresh()
            }
        }
    }

    private fun removePrefix(entry: StoredNumberEntry) {
        databaseExecutor.execute {
            when (entry.listType) {
                com.redwooddigital.callshield.data.StoredNumberListType.ALLOWED_PREFIX ->
                    storedNumberRepository.deleteAllowedPrefix(entry.displayNumber.ifBlank { entry.normalizedNumber })
                else ->
                    storedNumberRepository.deleteBlockedPrefix(entry.displayNumber.ifBlank { entry.normalizedNumber })
            }
            runOnUiThread {
                message = "Prefix removed."
                refresh()
            }
        }
    }

    companion object {
        private const val REQUEST_SCREENING_ROLE = 1

        private val BLOCKED_DECISIONS = setOf(
            ScreenedCallLogPolicy.DECISION_REJECTED,
            ScreenedCallLogPolicy.DECISION_SILENCED,
        )
    }
}
