package com.redwooddigital.callshield

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.ContactsContract
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.redwooddigital.callshield.data.CallHandlingSettingsRepository
import com.redwooddigital.callshield.data.CallShieldDatabase
import com.redwooddigital.callshield.data.CommunityBlocklistStore
import com.redwooddigital.callshield.data.CommunitySourceSettings
import com.redwooddigital.callshield.data.ContactNumberSource
import com.redwooddigital.callshield.data.ScreenedCallLogEntry
import com.redwooddigital.callshield.data.ScreenedCallLogRepository
import com.redwooddigital.callshield.data.ScreeningModeSettings
import com.redwooddigital.callshield.data.StoredNumberEntry
import com.redwooddigital.callshield.data.StoredNumberListType
import com.redwooddigital.callshield.data.StoredNumberRepository
import com.redwooddigital.callshield.network.BlocklistSourceUrl
import com.redwooddigital.callshield.network.CommunityBlocklistRefresher
import com.redwooddigital.callshield.network.RefreshResult
import com.redwooddigital.callshield.reliability.BatteryOptimizationPromptPolicy
import com.redwooddigital.callshield.role.ScreeningRoleOnboarding
import com.redwooddigital.callshield.role.ScreeningRoleState
import com.redwooddigital.callshield.role.ScreeningRoleUi
import com.redwooddigital.callshield.screening.BlockDecider
import com.redwooddigital.callshield.screening.BlockedCallAction
import com.redwooddigital.callshield.screening.ContactRulePolicy
import com.redwooddigital.callshield.screening.ContactsOnlyTileService
import com.redwooddigital.callshield.screening.CountryCallingCodes
import com.redwooddigital.callshield.screening.QuietHoursSchedule
import com.redwooddigital.callshield.screening.ScreenedCallLogPolicy
import com.redwooddigital.callshield.screening.ScreeningRulesRefresher
import com.redwooddigital.callshield.ui.ActivityCallbackGate
import com.redwooddigital.callshield.ui.BlockWinMoment
import com.redwooddigital.callshield.ui.BlockWinMomentTrigger
import com.redwooddigital.callshield.ui.DiagnosticsUiState
import com.redwooddigital.callshield.ui.CallShieldActions
import com.redwooddigital.callshield.ui.CallShieldApp
import com.redwooddigital.callshield.ui.CallShieldMessage
import com.redwooddigital.callshield.ui.CallShieldUiState
import com.redwooddigital.callshield.ui.PermissionPromptOutcome
import com.redwooddigital.callshield.ui.PhoneNumberEntryFormatter
import com.redwooddigital.callshield.ui.QuietHoursUiPolicy
import com.redwooddigital.callshield.ui.ScreenedCallLogNumber
import com.redwooddigital.callshield.ui.permissionPromptOutcome
import com.redwooddigital.callshield.ui.shouldDirectToSettings
import com.redwooddigital.callshield.ui.shouldAutoRequestNotificationsPermission
import com.redwooddigital.callshield.ui.shouldRequestNotificationsPermissionForUserAction
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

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
    private val callbackGate = ActivityCallbackGate()
    private var roleRequestDenied = false
    private var editingBlockedNumber: StoredNumberEntry? = null
    private var editingAllowedNumber: StoredNumberEntry? = null
    private var editingPrefix: StoredNumberEntry? = null

    private var uiState by mutableStateOf(initialState())
    private var nextMessageId = 0L
    private var nextBlockWinMomentId = 0L
    private var message by mutableStateOf<CallShieldMessage?>(null)

    private lateinit var actions: CallShieldActions

    private val communityImportLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            importCommunityBlocklist(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storedNumberRepository = StoredNumberRepository(
            CallShieldDatabase.getInstance(this).storedNumberDao()
        )
        callHandlingSettingsRepository = CallHandlingSettingsRepository(this)
        screenedCallLogRepository = ScreenedCallLogRepository(
            CallShieldDatabase.getInstance(this).screenedCallLogDao()
        )
        uiState = uiState.copy(showOnboarding = shouldShowOnboarding())
        actions = buildActions()

        setContent {
            CallShieldApp(
                state = uiState,
                actions = actions,
                message = message,
                onMessageShown = { message = null },
            )
        }
        ScreeningRulesRefresher.refreshAsync(this)
        refresh()
        maybeRequestContactsForScreening()
        maybeRequestNotificationsPermission()
    }

    override fun onResume() {
        super.onResume()
        if (::storedNumberRepository.isInitialized) {
            ScreeningRulesRefresher.refreshAsync(this)
            refresh()
        }
    }

    override fun onDestroy() {
        callbackGate.markDestroyed()
        databaseExecutor.shutdown()
        super.onDestroy()
    }

    @Deprecated("startActivityForResult is sufficient for this minSdk 29 baseline.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_SCREENING_ROLE) {
            roleRequestDenied = !isScreeningRoleHeld()
            refresh()
        } else if (requestCode == REQUEST_PICK_BLOCKED_CONTACT) {
            if (resultCode == Activity.RESULT_OK) {
                handlePickedBlockedContact(data)
            } else {
                showMessage("No contact selected.")
            }
        }
    }

    private fun buildActions(): CallShieldActions = CallShieldActions(
        onRequestRole = ::requestScreeningRole,
        onSubmitBlockedNumber = ::submitBlockedNumber,
        onSubmitBlockedNumberWithLabel = ::submitBlockedNumberWithLabel,
        onSubmitAllowedNumberWithLabel = ::submitAllowedNumberWithLabel,
        onPickBlockedContact = ::pickBlockedContact,
        onBlockScreenedCall = ::blockScreenedCall,
        onAllowScreenedCall = ::allowScreenedCall,
        onFinishOnboarding = ::finishOnboarding,
        onStartEditBlocked = { entry ->
            editingBlockedNumber = entry
            editingAllowedNumber = null
            editingPrefix = null
            refresh()
        },
        onStartEditAllowed = { entry ->
            editingAllowedNumber = entry
            editingBlockedNumber = null
            editingPrefix = null
            refresh()
        },
        onStartEditPrefix = { entry ->
            editingPrefix = entry
            editingBlockedNumber = null
            editingAllowedNumber = null
            refresh()
        },
        onCancelEdit = {
            editingBlockedNumber = null
            editingAllowedNumber = null
            editingPrefix = null
            refresh()
        },
        onRemoveBlocked = ::removeBlockedNumber,
        onRemoveAllowed = ::removeAllowedNumber,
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
        onToggleContactsOnly = { checked ->
            ScreeningModeSettings(applicationContext).setContactsOnlyMode(checked)
            ContactsOnlyTileService.requestRefresh(applicationContext)
            if (checked) maybeRequestContactsForScreening()
            ScreeningRulesRefresher.refreshAsync(this)
            showMessage(
                if (checked) {
                    "Only your contacts and allow list will ring."
                } else {
                    "Callers outside your contacts can ring again."
                }
            )
            refresh()
        },
        onToggleRepeatCallers = { checked ->
            callHandlingSettingsRepository.setLetRepeatCallersThrough(checked)
            refresh()
        },
        onToggleInternational = { checked ->
            if (checked && callHandlingSettingsRepository.currentSettings().homeCountryCode.isBlank()) {
                detectedCountryCode()?.let(callHandlingSettingsRepository::setHomeCountryCode)
            }
            callHandlingSettingsRepository.setBlockInternationalCalls(checked)
            if (checked) maybeRequestContactsForScreening()
            ScreeningRulesRefresher.refreshAsync(this)
            if (checked && callHandlingSettingsRepository.currentSettings().homeCountryCode.isBlank()) {
                showMessage("Enter your country code so CallShield knows which calls are from home.")
            }
            refresh()
        },
        onSaveHomeCountryCode = { raw ->
            callHandlingSettingsRepository.setHomeCountryCode(raw)
            showMessage(if (raw.isBlank()) "Country code cleared." else "Country code saved.")
            refresh()
        },
        onSaveOwnNumber = { raw ->
            callHandlingSettingsRepository.setOwnNumber(raw)
            showMessage(if (raw.isBlank()) "Your number was cleared." else "Your number was saved.")
            refresh()
        },
        onToggleBlockedCallAlerts = { checked ->
            callHandlingSettingsRepository.setBlockedCallAlertsEnabled(checked)
            if (checked) requestNotificationsPermissionForAlertsToggle()
            refresh()
        },
        onSetBlockedCallAction = { action ->
            callHandlingSettingsRepository.setBlockedCallAction(action)
            showMessage(
                when (action) {
                    BlockedCallAction.REJECT -> "Blocked calls will be rejected."
                    BlockedCallAction.SILENCE -> "Blocked calls will ring quietly."
                }
            )
            refresh()
        },
        onToggleSkipBlockedCallLog = { checked ->
            callHandlingSettingsRepository.setSkipBlockedCallLog(checked)
            showMessage(
                if (checked) {
                    "Rejected blocked calls will skip the call log."
                } else {
                    "Rejected blocked calls can appear in the call log."
                }
            )
            refresh()
        },
        onToggleSkipBlockedCallNotification = { checked ->
            callHandlingSettingsRepository.setSkipBlockedCallNotification(checked)
            showMessage(
                if (checked) {
                    "Rejected blocked calls will skip missed-call notifications."
                } else {
                    "Rejected blocked calls can show missed-call notifications."
                }
            )
            refresh()
        },
        onToggleBlockWinHaptics = { checked ->
            setBlockWinHapticsEnabled(checked)
            showMessage(if (checked) "Block haptics turned on." else "Block haptics turned off.")
            refresh()
        },
        onRequestContactsForScreening = ::requestContactsForScreening,
        onRequestNotificationsPermission = ::requestNotificationsPermission,
        onRequestBatteryOptimizationExemption = ::requestBatteryOptimizationExemption,
        onRefreshState = ::refresh,
        onAddBlockedPrefix = { raw -> addPrefix(raw, allow = false) },
        onAddAllowedPrefix = { raw -> addPrefix(raw, allow = true) },
        onRemovePrefix = ::removePrefix,
        onSaveQuietHoursSchedule = ::saveQuietHoursSchedule,
        onImportCommunityBlocklist = ::importCommunityBlocklist,
        onClearCommunityBlocklist = ::clearCommunityBlocklist,
        onSaveCommunitySourceUrl = ::saveCommunitySourceUrl,
        onClearCommunitySourceUrl = ::clearCommunitySourceUrl,
        onRefreshCommunityBlocklist = ::refreshCommunityBlocklist,
    )

    private fun initialState(): CallShieldUiState {
        val unavailableRole = ScreeningRoleUi(
            title = "CallShield",
            body = "Loading...",
            profileGuidance = "",
            actionText = "Turn on",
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
            isMultiUser = hasMultipleProfiles(),
        )
        return ScreeningRoleOnboarding.render(state) to held
    }

    /**
     * True only when the phone is set up with more than one profile/user (e.g. a
     * work profile). On a typical single-profile phone this is false, so the
     * multi-profile guidance stays hidden. Standard Android API — no platform
     * assumptions.
     */
    /** Calling code for the SIM's (or else the network's) country, if we know it. */
    private fun detectedCountryCode(): String? =
        runCatching {
            val telephony = getSystemService(android.telephony.TelephonyManager::class.java)
            CountryCallingCodes.forIso(telephony?.simCountryIso?.ifBlank { null })
                ?: CountryCallingCodes.forIso(telephony?.networkCountryIso)
        }.getOrNull()

    private fun hasMultipleProfiles(): Boolean =
        runCatching {
            getSystemService(android.os.UserManager::class.java)
                ?.userProfiles
                ?.size
                ?.let { it > 1 } == true
        }.getOrDefault(false)

    private fun refresh() {
        if (!callbackGate.isAlive) return
        val (roleUi, held) = currentRoleUi()
        val settings = callHandlingSettingsRepository.currentSettings()
        val editingBlocked = editingBlockedNumber
        val editingAllowed = editingAllowedNumber
        val editingCurrentPrefix = editingPrefix
        val blockWinMoment = uiState.blockWinMoment
        val contactsGranted = isPermissionGranted(Manifest.permission.READ_CONTACTS)
        val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)
        val batteryOptimizationExempt = isIgnoringBatteryOptimizations()
        val detectedCountry = detectedCountryCode().orEmpty()
        val appContext = applicationContext
        executeDatabaseTask {
            val blocked = storedNumberRepository.blockedEntries()
            val allowed = storedNumberRepository.allowedEntries()
            val blockedPrefixes = storedNumberRepository.blockedPrefixEntries()
            val allowedPrefixes = storedNumberRepository.allowedPrefixEntries()
            val log = screenedCallLogRepository.recentEntries(limit = 200)
            val blockedCount = log.count { it.decision in BLOCKED_DECISIONS }
            val baseRuleSets = storedNumberRepository.currentRuleSets()
            val contactsOnly = ScreeningModeSettings(appContext).isContactsOnlyMode()
            val contacts =
                if (ContactRulePolicy.needsContacts(contactsOnly, settings) && contactsGranted) {
                    ContactNumberSource(appContext).normalizedContactNumbers()
                } else {
                    emptySet()
                }
            val community = CommunityBlocklistStore(appContext).currentNumbers()
            val communitySourceUrl = CommunitySourceSettings(appContext).sourceUrl().orEmpty()
            val diagnosticRuleSets = baseRuleSets.copy(
                communityBlockedNumbers = community,
                contactsOnlyMode = contactsOnly,
                contactNumbers = contacts,
            ).normalized()
            val totalStoredRuleCount = diagnosticRuleSets.blockedNumbers.size +
                diagnosticRuleSets.communityBlockedNumbers.size +
                diagnosticRuleSets.allowedNumbers.size +
                diagnosticRuleSets.blockedPrefixes.size +
                diagnosticRuleSets.allowedPrefixes.size
            runOnUiThreadIfAlive {
                uiState = CallShieldUiState(
                    role = roleUi,
                    roleIsHeld = held,
                    settings = settings,
                    blockedEntries = blocked,
                    allowedEntries = allowed,
                    blockedPrefixEntries = blockedPrefixes,
                    allowedPrefixEntries = allowedPrefixes,
                    screenedCalls = log.take(20),
                    statsCalls = log,
                    blockedCount = blockedCount,
                    blockWinHapticsEnabled = blockWinHapticsEnabled(),
                    blockWinMoment = blockWinMoment,
                    editingNumber = editingBlocked,
                    editingAllowedNumber = editingAllowed,
                    editingPrefix = editingCurrentPrefix,
                    showOnboarding = shouldShowOnboarding(),
                    communityBlocklistCount = community.size,
                    communitySourceUrl = communitySourceUrl,
                    contactsOnlyMode = contactsOnly,
                    detectedCountryCode = detectedCountry,
                    diagnostics = DiagnosticsUiState(
                        readContactsGranted = contactsGranted,
                        postNotificationsGranted = notificationsGranted,
                        blocklistCountLoaded = true,
                        totalStoredRuleCount = totalStoredRuleCount,
                        ruleSummary = BlockDecider.debugRuleSummary(diagnosticRuleSets),
                        ruleSets = diagnosticRuleSets,
                        batteryOptimizationExempt = batteryOptimizationExempt,
                        shouldPromptBatteryOptimization =
                            BatteryOptimizationPromptPolicy.shouldPrompt(batteryOptimizationExempt),
                    ),
                )
            }
        }
    }

    /**
     * Android only routes calls from numbers NOT in your contacts to a
     * CallScreeningService — UNLESS the screener holds READ_CONTACTS. Without
     * this grant, blocking any saved contact silently fails (the call never
     * reaches us). Holding the permission lifts that gate so we screen ALL
     * calls. On GrapheneOS you can pair this with Contact Scopes to expose an
     * empty contacts list — we never read contacts for the blocklist itself.
     */
    // True only while a permission request the USER explicitly initiated is in
    // flight, so the "open Settings" prompt never fires for the silent on-launch
    // auto-requests (callshield-6yn).
    private var permissionRequestUserInitiated = false

    private fun maybeRequestContactsForScreening() {
        if (!isPermissionGranted(Manifest.permission.READ_CONTACTS)) {
            launchPermissionRequest(
                Manifest.permission.READ_CONTACTS,
                REQUEST_CONTACTS_FOR_SCREENING,
                userInitiated = false,
            )
        }
    }

    private fun requestContactsForScreening() {
        if (isPermissionGranted(Manifest.permission.READ_CONTACTS)) {
            showMessage("Contacts permission is already granted.")
            refresh()
            return
        }
        launchPermissionRequest(
            Manifest.permission.READ_CONTACTS,
            REQUEST_CONTACTS_FOR_SCREENING,
            userInitiated = true,
        )
    }

    /**
     * Ask for notification posting once on launch (API 33+) so the blocked-call
     * alert can appear. Only prompts when the alert setting is on; if the user
     * denies it, blocking still works — the alert is simply suppressed.
     */
    private fun maybeRequestNotificationsPermission() {
        val preferences = getSharedPreferences(UI_PREFS_NAME, MODE_PRIVATE)
        if (!shouldAutoRequestNotificationsPermission(
                atLeastTiramisu = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                alertsEnabled = callHandlingSettingsRepository.currentSettings().blockedCallAlertsEnabled,
                permissionGranted = isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS),
                alreadyAutoPrompted = preferences.getBoolean(KEY_NOTIFICATION_PERMISSION_AUTO_PROMPTED, false),
            )
        ) return

        preferences.edit()
            .putBoolean(KEY_NOTIFICATION_PERMISSION_AUTO_PROMPTED, true)
            .apply()
        launchPermissionRequest(
            Manifest.permission.POST_NOTIFICATIONS,
            REQUEST_POST_NOTIFICATIONS,
            userInitiated = false,
        )
    }

    private fun requestNotificationsPermissionForAlertsToggle() {
        if (!shouldRequestNotificationsPermissionForUserAction(
                atLeastTiramisu = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                permissionGranted = isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS),
            )
        ) return
        launchPermissionRequest(
            Manifest.permission.POST_NOTIFICATIONS,
            REQUEST_POST_NOTIFICATIONS,
            userInitiated = true,
        )
    }

    private fun requestNotificationsPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            showMessage("Blocked-call alerts are available on this Android version.")
            refresh()
            return
        }
        if (isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)) {
            showMessage("Notification permission is already granted.")
            refresh()
            return
        }
        launchPermissionRequest(
            Manifest.permission.POST_NOTIFICATIONS,
            REQUEST_POST_NOTIFICATIONS,
            userInitiated = true,
        )
    }

    private fun launchPermissionRequest(permission: String, requestCode: Int, userInitiated: Boolean) {
        permissionRequestUserInitiated = userInitiated
        requestPermissions(arrayOf(permission), requestCode)
    }

    private fun isPermissionGranted(permission: String): Boolean {
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        val powerManager = getSystemService(PowerManager::class.java) ?: return false
        return powerManager.isIgnoringBatteryOptimizations(packageName)
    }

    private fun requestBatteryOptimizationExemption() {
        if (!BatteryOptimizationPromptPolicy.shouldPrompt(isIgnoringBatteryOptimizations())) {
            showMessage("Battery optimization is already off for CallShield.")
            refresh()
            return
        }
        val requestIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        val fallbackIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        val launched = runCatching { startActivity(requestIntent) }.isSuccess
        if (!launched) {
            runCatching { startActivity(fallbackIntent) }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CONTACTS_FOR_SCREENING || requestCode == REQUEST_POST_NOTIFICATIONS) {
            // Consume the user-initiated flag for this result; only an explicit
            // grant tap may surface the Settings prompt, never the on-launch
            // auto-requests (callshield-6yn).
            val userInitiated = permissionRequestUserInitiated
            permissionRequestUserInitiated = false
            if (requestCode == REQUEST_CONTACTS_FOR_SCREENING) {
                refreshScreeningRulesBlocking()
                if (shouldDirectToSettings(
                        userInitiated,
                        runtimePermissionOutcome(Manifest.permission.READ_CONTACTS, grantResults),
                    )
                ) {
                    showMessage(
                        text = "Turn on Contacts access in Settings so CallShield can screen calls from saved contacts.",
                        actionLabel = "Settings",
                        onAction = ::openAppSettings,
                    )
                }
            } else if (shouldDirectToSettings(
                    userInitiated,
                    runtimePermissionOutcome(Manifest.permission.POST_NOTIFICATIONS, grantResults),
                )
            ) {
                showMessage(
                    text = "Turn on notifications in Settings so CallShield can alert you about blocked calls.",
                    actionLabel = "Settings",
                    onAction = ::openAppSettings,
                )
            }
            refresh()
        }
    }

    private fun runtimePermissionOutcome(permission: String, grantResults: IntArray): PermissionPromptOutcome =
        permissionPromptOutcome(
            granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED ||
                isPermissionGranted(permission),
            showRationale = shouldShowRequestPermissionRationale(permission),
        )

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching { startActivity(intent) }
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
        submitBlockedNumberWithLabel(rawNumber, null)
    }

    private fun submitBlockedNumberWithLabel(rawNumber: String, label: String?) {
        val entryBeingEdited = editingBlockedNumber
        executeDatabaseTask {
            val saved = if (entryBeingEdited != null) {
                storedNumberRepository.replaceBlockedEntry(entryBeingEdited, rawNumber, label)
            } else {
                storedNumberRepository.upsertBlockedNumber(rawNumber, label)
            }
            refreshScreeningRulesBlocking()
            runOnUiThreadIfAlive {
                editingBlockedNumber = null
                if (saved && entryBeingEdited == null) {
                    uiState = uiState.copy(
                        blockWinMoment = nextBlockWinMoment(BlockWinMomentTrigger.NEW_BLOCKED_NUMBER),
                    )
                }
                showMessage(if (saved) {
                    if (entryBeingEdited != null) "Blocked number updated." else "Number added to the blocklist."
                } else {
                    "Enter a phone number like (555) 123-4567. For numbers outside the US, add the country code."
                })
                refresh()
            }
        }
    }

    private fun submitAllowedNumberWithLabel(rawNumber: String, label: String?) {
        val entryBeingEdited = editingAllowedNumber
        executeDatabaseTask {
            val saved = if (entryBeingEdited != null) {
                storedNumberRepository.replaceAllowedEntry(entryBeingEdited, rawNumber, label)
            } else {
                storedNumberRepository.upsertAllowedNumber(rawNumber, label)
            }
            if (saved) {
                storedNumberRepository.deleteBlockedNumber(rawNumber)
            }
            refreshScreeningRulesBlocking()
            runOnUiThreadIfAlive {
                if (saved) {
                    editingAllowedNumber = null
                }
                showMessage(if (saved) {
                    if (entryBeingEdited != null) "Allowed number updated." else "Number added to the allowlist."
                } else {
                    "Enter a phone number like (555) 123-4567. For numbers outside the US, add the country code."
                })
                refresh()
            }
        }
    }

    private fun removeBlockedNumber(entry: StoredNumberEntry) {
        executeDatabaseTask {
            storedNumberRepository.deleteBlockedEntry(entry)
            refreshScreeningRulesBlocking()
            runOnUiThreadIfAlive {
                if (editingBlockedNumber?.normalizedNumber == entry.normalizedNumber) {
                    editingBlockedNumber = null
                }
                showMessage(
                    text = "Blocked number removed.",
                    actionLabel = "Undo",
                    onAction = { restoreBlockedNumber(entry) },
                )
                refresh()
            }
        }
    }

    private fun removeAllowedNumber(entry: StoredNumberEntry) {
        executeDatabaseTask {
            storedNumberRepository.deleteAllowedEntry(entry)
            refreshScreeningRulesBlocking()
            runOnUiThreadIfAlive {
                if (editingAllowedNumber?.normalizedNumber == entry.normalizedNumber) {
                    editingAllowedNumber = null
                }
                showMessage("Allowed number removed.")
                refresh()
            }
        }
    }

    private fun blockScreenedCall(entry: ScreenedCallLogEntry) {
        val number = savableLogNumber(entry)
        if (number == null) {
            showMessage("This call did not include a phone number to block.")
            return
        }
        executeDatabaseTask {
            storedNumberRepository.deleteAllowedNumber(number)
            val saved = storedNumberRepository.upsertBlockedNumber(number)
            refreshScreeningRulesBlocking()
            runOnUiThreadIfAlive {
                if (saved) {
                    uiState = uiState.copy(
                        blockWinMoment = nextBlockWinMoment(BlockWinMomentTrigger.RECENT_CALL_BLOCKED),
                    )
                }
                showMessage(if (saved) "Caller added to the blocklist." else "That caller could not be blocked.")
                refresh()
            }
        }
    }

    private fun allowScreenedCall(entry: ScreenedCallLogEntry) {
        val number = savableLogNumber(entry)
        if (number == null) {
            showMessage("This call did not include a phone number to allow.")
            return
        }
        executeDatabaseTask {
            storedNumberRepository.deleteBlockedNumber(number)
            val saved = storedNumberRepository.upsertAllowedNumber(number)
            refreshScreeningRulesBlocking()
            runOnUiThreadIfAlive {
                showMessage(if (saved) "Caller will always be allowed." else "That caller could not be allowed.")
                refresh()
            }
        }
    }

    private fun savableLogNumber(entry: ScreenedCallLogEntry): String? {
        return ScreenedCallLogNumber.savableValue(entry)
    }

    private fun restoreBlockedNumber(entry: StoredNumberEntry) {
        executeDatabaseTask {
            val saved = storedNumberRepository.restoreBlockedEntry(entry)
            refreshScreeningRulesBlocking()
            runOnUiThreadIfAlive {
                showMessage(if (saved) "Blocked number restored." else "That number could not be restored.")
                refresh()
            }
        }
    }

    private fun pickBlockedContact() {
        val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
        try {
            startActivityForResult(intent, REQUEST_PICK_BLOCKED_CONTACT)
        } catch (_: ActivityNotFoundException) {
            showMessage("No contacts app is available. Paste or type the number instead.")
        }
    }

    private fun handlePickedBlockedContact(data: Intent?) {
        val contactUri = data?.data
        if (contactUri == null) {
            showMessage("No contact selected.")
            return
        }
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
        val pickedNumber = runCatching {
            contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (numberIndex < 0) return@use null
                cursor.getString(numberIndex)
            }
        }.getOrNull()

        if (pickedNumber.isNullOrBlank()) {
            showMessage("That contact has no phone number visible here. Paste or type it instead.")
            return
        }
        submitBlockedNumber(PhoneNumberEntryFormatter.valueForSubmit(pickedNumber))
    }

    private fun addPrefix(rawPrefix: String, allow: Boolean) {
        val targetListType = if (allow) StoredNumberListType.ALLOWED_PREFIX else StoredNumberListType.BLOCKED_PREFIX
        val entryBeingEdited = editingPrefix?.takeIf { entry ->
            entry.listType == targetListType
        }
        executeDatabaseTask {
            val saved = if (entryBeingEdited != null) {
                storedNumberRepository.replacePrefixEntry(entryBeingEdited, rawPrefix)
            } else if (allow) {
                storedNumberRepository.upsertAllowedPrefix(rawPrefix)
            } else {
                storedNumberRepository.upsertBlockedPrefix(rawPrefix)
            }
            refreshScreeningRulesBlocking()
            runOnUiThreadIfAlive {
                if (saved) {
                    editingPrefix = null
                }
                showMessage(when {
                    !saved -> "Enter an area or country code like +44 or +1 555."
                    entryBeingEdited != null && allow -> "Allowed code updated."
                    entryBeingEdited != null -> "Blocked code updated."
                    allow -> "Allowed code saved."
                    else -> "Blocked code saved."
                })
                refresh()
            }
        }
    }

    private fun removePrefix(entry: StoredNumberEntry) {
        executeDatabaseTask {
            when (entry.listType) {
                com.redwooddigital.callshield.data.StoredNumberListType.ALLOWED_PREFIX ->
                    storedNumberRepository.deleteAllowedPrefix(entry.displayNumber.ifBlank { entry.normalizedNumber })
                else ->
                    storedNumberRepository.deleteBlockedPrefix(entry.displayNumber.ifBlank { entry.normalizedNumber })
            }
            refreshScreeningRulesBlocking()
            runOnUiThreadIfAlive {
                if (editingPrefix?.normalizedNumber == entry.normalizedNumber &&
                    editingPrefix?.listType == entry.listType
                ) {
                    editingPrefix = null
                }
                showMessage("Code removed.")
                refresh()
            }
        }
    }

    private fun saveQuietHoursSchedule(schedule: QuietHoursSchedule) {
        val previous = callHandlingSettingsRepository.currentSettings().quietHoursSchedule
        callHandlingSettingsRepository.setQuietHoursSchedule(schedule)
        refreshScreeningRulesBlocking()
        showMessage(QuietHoursUiPolicy.saveMessage(previous, schedule))
        refresh()
    }

    private fun importCommunityBlocklist() {
        communityImportLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
    }

    private fun importCommunityBlocklist(uri: Uri?) {
        if (uri == null) {
            showMessage("Import cancelled.")
            return
        }
        val appContext = applicationContext
        executeDatabaseTask {
            val result = runCatching {
                val rawText = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Selected file could not be opened.")
                CommunityBlocklistStore(appContext).import(rawText)
            }
            refreshScreeningRulesBlocking()
            runOnUiThreadIfAlive {
                showMessage(
                    result.fold(
                        onSuccess = { added ->
                            if (added == 0) {
                                "No new community numbers found."
                            } else {
                                "Imported $added ${plural(added, "community number")}."
                            }
                        },
                        onFailure = { error -> "Couldn't import community list: ${error.message}" },
                    )
                )
                refresh()
            }
        }
    }

    private fun clearCommunityBlocklist() {
        executeDatabaseTask {
            CommunityBlocklistStore(applicationContext).clear()
            refreshScreeningRulesBlocking()
            runOnUiThreadIfAlive {
                showMessage("Community blocklist cleared.")
                refresh()
            }
        }
    }

    private fun saveCommunitySourceUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            clearCommunitySourceUrl()
            return
        }
        if (!BlocklistSourceUrl.isAllowed(trimmed)) {
            showMessage("Enter an https URL with a host.")
            refresh()
            return
        }
        CommunitySourceSettings(this).setSourceUrl(trimmed)
        showMessage("Community source saved.")
        refresh()
    }

    private fun clearCommunitySourceUrl() {
        CommunitySourceSettings(this).clearSourceUrl()
        showMessage("Community source cleared.")
        refresh()
    }

    private fun refreshCommunityBlocklist() {
        val appContext = applicationContext
        executeDatabaseTask {
            val result = CommunityBlocklistRefresher(appContext).refreshConfigured()
            runOnUiThreadIfAlive {
                showMessage(messageForCommunityRefresh(result))
                refresh()
            }
        }
    }

    private fun showMessage(
        text: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
    ) {
        if (!callbackGate.isAlive) return
        message = CallShieldMessage(
            id = ++nextMessageId,
            text = text,
            actionLabel = actionLabel,
            onAction = onAction,
        )
    }

    private fun nextBlockWinMoment(trigger: BlockWinMomentTrigger): BlockWinMoment =
        BlockWinMoment(id = ++nextBlockWinMomentId, trigger = trigger)

    private fun refreshScreeningRulesBlocking() {
        ScreeningRulesRefresher.refreshBlocking(applicationContext)
    }

    private fun executeDatabaseTask(task: () -> Unit) {
        if (!callbackGate.isAlive || databaseExecutor.isShutdown) return
        try {
            databaseExecutor.execute {
                if (callbackGate.isAlive) {
                    task()
                }
            }
        } catch (exception: RejectedExecutionException) {
            if (callbackGate.isAlive) throw exception
        }
    }

    private fun runOnUiThreadIfAlive(block: () -> Unit) {
        runOnUiThread {
            callbackGate.runIfAlive(block)
        }
    }

    private fun shouldShowOnboarding(): Boolean =
        !getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getBoolean(KEY_ONBOARDING_SEEN, false)

    private fun blockWinHapticsEnabled(): Boolean =
        getSharedPreferences(UI_PREFS_NAME, MODE_PRIVATE)
            .getBoolean(KEY_BLOCK_WIN_HAPTICS_ENABLED, true)

    private fun setBlockWinHapticsEnabled(enabled: Boolean) {
        getSharedPreferences(UI_PREFS_NAME, MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BLOCK_WIN_HAPTICS_ENABLED, enabled)
            .apply()
    }

    private fun finishOnboarding() {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ONBOARDING_SEEN, true)
            .apply()
        refresh()
    }

    private fun messageForCommunityRefresh(result: RefreshResult): String =
        when (result) {
            is RefreshResult.Success ->
                if (result.addedCount == 0) {
                    "Community blocklist is already up to date."
                } else {
                    "Added ${result.addedCount} ${plural(result.addedCount, "community number")}."
                }
            RefreshResult.NoSourceConfigured -> "Save a community source URL first."
            RefreshResult.InvalidUrl -> "Enter an https URL with a host."
            is RefreshResult.Failed -> "Community refresh failed: ${result.message}"
        }

    private fun plural(count: Int, word: String): String = if (count == 1) word else "${word}s"

    companion object {
        private const val REQUEST_SCREENING_ROLE = 1
        private const val REQUEST_PICK_BLOCKED_CONTACT = 2
        private const val REQUEST_CONTACTS_FOR_SCREENING = 3
        private const val REQUEST_POST_NOTIFICATIONS = 4
        private const val PREFS_NAME = "callshield_onboarding"
        private const val KEY_ONBOARDING_SEEN = "seen"
        private const val UI_PREFS_NAME = "callshield_ui_preferences"
        private const val KEY_BLOCK_WIN_HAPTICS_ENABLED = "block_win_haptics_enabled"
        private const val KEY_NOTIFICATION_PERMISSION_AUTO_PROMPTED = "notification_permission_auto_prompted"

        private val BLOCKED_DECISIONS = setOf(
            ScreenedCallLogPolicy.DECISION_REJECTED,
            ScreenedCallLogPolicy.DECISION_SILENCED,
        )
    }
}
