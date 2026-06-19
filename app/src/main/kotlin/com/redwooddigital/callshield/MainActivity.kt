package com.redwooddigital.callshield

import android.app.Activity
import android.app.role.RoleManager
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.redwooddigital.callshield.data.CallHandlingSettingsRepository
import com.redwooddigital.callshield.data.CallShieldDatabase
import com.redwooddigital.callshield.data.ScreenedCallLogEntry
import com.redwooddigital.callshield.data.ScreenedCallLogRepository
import com.redwooddigital.callshield.data.StoredNumberEntry
import com.redwooddigital.callshield.data.StoredNumberInput
import com.redwooddigital.callshield.data.StoredNumberRepository
import com.redwooddigital.callshield.role.ScreeningRoleOnboarding
import com.redwooddigital.callshield.role.ScreeningRoleState
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors

/**
 * Entry point for granting the CALL_SCREENING role so CallShield's
 * [com.redwooddigital.callshield.screening.CallShieldScreeningService] can
 * intercept incoming calls in THIS profile.
 *
 * GrapheneOS note: the role is per-profile. To cover both owner and secondary
 * profiles, the user installs CallShield and grants the role in each profile
 * they answer calls from (screening only fires while a profile is foreground).
 *
 * The blocklist management screen replaces this minimal onboarding surface in a
 * later bead.
 */
class MainActivity : Activity() {
    private lateinit var titleView: TextView
    private lateinit var bodyView: TextView
    private lateinit var profileGuidanceView: TextView
    private lateinit var requestRoleButton: Button
    private lateinit var blockedNumberInput: EditText
    private lateinit var blockedNumberActionButton: Button
    private lateinit var blockedNumberCancelButton: Button
    private lateinit var blockedNumberStatusView: TextView
    private lateinit var blockedNumberRows: LinearLayout
    private lateinit var storedNumberRepository: StoredNumberRepository
    private lateinit var callHandlingSettingsRepository: CallHandlingSettingsRepository
    private lateinit var failedVerificationCheckbox: CheckBox
    private lateinit var withheldNumberCheckbox: CheckBox
    private lateinit var neighborSpoofCheckbox: CheckBox
    private lateinit var ownNumberInput: EditText
    private lateinit var spamRulesStatusView: TextView
    private lateinit var blockedPrefixInput: EditText
    private lateinit var allowedPrefixInput: EditText
    private lateinit var screenedCallLogRepository: ScreenedCallLogRepository
    private lateinit var screenedCallLogStatusView: TextView
    private lateinit var screenedCallLogRows: LinearLayout

    private val databaseExecutor = Executors.newSingleThreadExecutor()
    private val dateTimeFormat = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
    private var roleRequestDenied = false
    private var editingBlockedNumber: StoredNumberEntry? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storedNumberRepository = StoredNumberRepository(
            CallShieldDatabase.getInstance(this).storedNumberDao()
        )
        callHandlingSettingsRepository = CallHandlingSettingsRepository(this)
        screenedCallLogRepository = ScreenedCallLogRepository(
            CallShieldDatabase.getInstance(this).screenedCallLogDao()
        )
        setContentView(createContentView())
        refreshRoleState()
        refreshCallHandlingSettings()
        refreshBlockedNumbers()
        refreshScreenedCallLog()
    }

    override fun onResume() {
        super.onResume()
        if (::titleView.isInitialized) {
            refreshRoleState()
            refreshCallHandlingSettings()
            refreshBlockedNumbers()
            refreshScreenedCallLog()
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
            refreshRoleState()
        }
    }

    private fun createContentView(): View {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)

            titleView = TextView(this@MainActivity).apply {
                textSize = 24f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(getColor(R.color.callshield_text_primary))
            }
            bodyView = TextView(this@MainActivity).apply {
                textSize = 16f
                setTextColor(getColor(R.color.callshield_text_primary))
                setPadding(0, 24, 0, 24)
            }
            requestRoleButton = Button(this@MainActivity).apply {
                setOnClickListener { requestScreeningRole() }
            }
            profileGuidanceView = TextView(this@MainActivity).apply {
                textSize = 15f
                setTextColor(getColor(R.color.callshield_text_secondary))
                setPadding(0, 32, 0, 0)
            }
            val spamRulesTitle = TextView(this@MainActivity).apply {
                text = "Spam rules"
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(getColor(R.color.callshield_text_primary))
                setPadding(0, 56, 0, 12)
            }
            failedVerificationCheckbox = CheckBox(this@MainActivity).apply {
                text = "Block failed caller verification"
                textSize = 16f
                setTextColor(getColor(R.color.callshield_text_primary))
                setOnCheckedChangeListener { _, isChecked ->
                    callHandlingSettingsRepository.setAutoBlockFailedVerification(isChecked)
                }
            }
            withheldNumberCheckbox = CheckBox(this@MainActivity).apply {
                text = "Block withheld numbers"
                textSize = 16f
                setTextColor(getColor(R.color.callshield_text_primary))
                setOnCheckedChangeListener { _, isChecked ->
                    callHandlingSettingsRepository.setBlockWithheldNumbers(isChecked)
                }
            }
            neighborSpoofCheckbox = CheckBox(this@MainActivity).apply {
                text = "Block neighbor-spoof numbers"
                textSize = 16f
                setTextColor(getColor(R.color.callshield_text_primary))
                setOnCheckedChangeListener { _, isChecked ->
                    callHandlingSettingsRepository.setBlockNeighborSpoofNumbers(isChecked)
                }
            }
            ownNumberInput = EditText(this@MainActivity).apply {
                hint = "Your number, e.g. +15551234567"
                inputType = InputType.TYPE_CLASS_PHONE
                setSingleLine(true)
                setTextColor(getColor(R.color.callshield_text_primary))
                setHintTextColor(getColor(R.color.callshield_text_secondary))
            }
            val saveSpamRulesButton = Button(this@MainActivity).apply {
                text = "Save spam rules"
                setOnClickListener { saveSpamRules() }
            }
            spamRulesStatusView = TextView(this@MainActivity).apply {
                textSize = 15f
                setTextColor(getColor(R.color.callshield_text_secondary))
                setPadding(0, 8, 0, 0)
            }
            blockedPrefixInput = EditText(this@MainActivity).apply {
                hint = "Blocked prefix, e.g. +44"
                inputType = InputType.TYPE_CLASS_PHONE
                setSingleLine(true)
                setTextColor(getColor(R.color.callshield_text_primary))
                setHintTextColor(getColor(R.color.callshield_text_secondary))
            }
            val saveBlockedPrefixButton = Button(this@MainActivity).apply {
                text = "Add blocked prefix"
                setOnClickListener { savePrefixRule(blockedPrefixInput, allow = false) }
            }
            allowedPrefixInput = EditText(this@MainActivity).apply {
                hint = "Allowed prefix, e.g. +4420"
                inputType = InputType.TYPE_CLASS_PHONE
                setSingleLine(true)
                setTextColor(getColor(R.color.callshield_text_primary))
                setHintTextColor(getColor(R.color.callshield_text_secondary))
            }
            val saveAllowedPrefixButton = Button(this@MainActivity).apply {
                text = "Add allowed prefix"
                setOnClickListener { savePrefixRule(allowedPrefixInput, allow = true) }
            }

            val blocklistTitle = TextView(this@MainActivity).apply {
                text = "Blocked numbers"
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(getColor(R.color.callshield_text_primary))
                setPadding(0, 56, 0, 12)
            }
            blockedNumberStatusView = TextView(this@MainActivity).apply {
                textSize = 15f
                setTextColor(getColor(R.color.callshield_text_secondary))
                setPadding(0, 0, 0, 16)
            }
            blockedNumberInput = EditText(this@MainActivity).apply {
                hint = "+15551234567"
                inputType = InputType.TYPE_CLASS_PHONE
                setSingleLine(true)
                setTextColor(getColor(R.color.callshield_text_primary))
                setHintTextColor(getColor(R.color.callshield_text_secondary))
            }
            blockedNumberActionButton = Button(this@MainActivity).apply {
                text = "Add"
                setOnClickListener { submitBlockedNumber() }
            }
            blockedNumberCancelButton = Button(this@MainActivity).apply {
                text = "Cancel"
                visibility = View.GONE
                setOnClickListener { clearBlockedNumberEditor() }
            }
            blockedNumberRows = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 16, 0, 0)
            }
            val screenedLogTitle = TextView(this@MainActivity).apply {
                text = "Recent screened calls"
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(getColor(R.color.callshield_text_primary))
                setPadding(0, 56, 0, 12)
            }
            screenedCallLogStatusView = TextView(this@MainActivity).apply {
                textSize = 15f
                setTextColor(getColor(R.color.callshield_text_secondary))
                setPadding(0, 0, 0, 16)
            }
            screenedCallLogRows = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 8, 0, 0)
            }

            addView(titleView)
            addView(bodyView)
            addView(requestRoleButton)
            addView(profileGuidanceView)
            addView(spamRulesTitle)
            addView(failedVerificationCheckbox)
            addView(withheldNumberCheckbox)
            addView(neighborSpoofCheckbox)
            addView(ownNumberInput)
            addView(saveSpamRulesButton)
            addView(spamRulesStatusView)
            addView(blockedPrefixInput)
            addView(saveBlockedPrefixButton)
            addView(allowedPrefixInput)
            addView(saveAllowedPrefixButton)
            addView(blocklistTitle)
            addView(blockedNumberStatusView)
            addView(blockedNumberInput)
            addView(blockedNumberActionButton)
            addView(blockedNumberCancelButton)
            addView(blockedNumberRows)
            addView(screenedLogTitle)
            addView(screenedCallLogStatusView)
            addView(screenedCallLogRows)
        }
        return ScrollView(this).apply {
            setBackgroundColor(getColor(R.color.callshield_surface))
            addView(content)
        }
    }

    private fun refreshRoleState() {
        val roleManager = getSystemService(RoleManager::class.java)
        val state = ScreeningRoleState(
            isAvailable = roleManager?.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) == true,
            isHeld = roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true,
            requestWasDenied = roleRequestDenied,
        )
        if (state.isHeld) {
            roleRequestDenied = false
        }

        val ui = ScreeningRoleOnboarding.render(state)
        titleView.text = ui.title
        bodyView.text = ui.body
        profileGuidanceView.text = ui.profileGuidance
        requestRoleButton.text = ui.actionText
        requestRoleButton.isEnabled = ui.actionEnabled
    }

    private fun requestScreeningRole() {
        val roleManager = getSystemService(RoleManager::class.java) ?: return
        if (!roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            refreshRoleState()
            return
        }
        if (roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
            roleRequestDenied = false
            refreshRoleState()
            return
        }

        val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
        startActivityForResult(intent, REQUEST_SCREENING_ROLE)
    }

    private fun isScreeningRoleHeld(): Boolean {
        val roleManager = getSystemService(RoleManager::class.java) ?: return false
        return roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }

    private fun refreshCallHandlingSettings() {
        val settings = callHandlingSettingsRepository.currentSettings()
        failedVerificationCheckbox.setOnCheckedChangeListener(null)
        failedVerificationCheckbox.isChecked = settings.autoBlockFailedVerification
        failedVerificationCheckbox.setOnCheckedChangeListener { _, isChecked ->
            callHandlingSettingsRepository.setAutoBlockFailedVerification(isChecked)
        }
        withheldNumberCheckbox.setOnCheckedChangeListener(null)
        withheldNumberCheckbox.isChecked = settings.blockWithheldNumbers
        withheldNumberCheckbox.setOnCheckedChangeListener { _, isChecked ->
            callHandlingSettingsRepository.setBlockWithheldNumbers(isChecked)
        }
        neighborSpoofCheckbox.setOnCheckedChangeListener(null)
        neighborSpoofCheckbox.isChecked = settings.blockNeighborSpoofNumbers
        neighborSpoofCheckbox.setOnCheckedChangeListener { _, isChecked ->
            callHandlingSettingsRepository.setBlockNeighborSpoofNumbers(isChecked)
        }
        if (ownNumberInput.text.toString() != settings.ownNumber) {
            ownNumberInput.setText(settings.ownNumber)
        }
    }

    private fun saveSpamRules() {
        val rawOwnNumber = ownNumberInput.text.toString()
        if (rawOwnNumber.isNotBlank() && StoredNumberInput.normalizedOrNull(rawOwnNumber) == null) {
            ownNumberInput.error = "Use E.164 format, e.g. +15551234567"
            return
        }

        ownNumberInput.error = null
        callHandlingSettingsRepository.setOwnNumber(rawOwnNumber)
        spamRulesStatusView.text = "Spam rules saved."
    }

    private fun savePrefixRule(input: EditText, allow: Boolean) {
        val rawPrefix = input.text.toString()
        if (StoredNumberInput.normalizedOrNull(rawPrefix) == null) {
            input.error = "Use a prefix like +44 or +1555"
            return
        }

        input.error = null
        databaseExecutor.execute {
            val saved = if (allow) {
                storedNumberRepository.upsertAllowedPrefix(rawPrefix)
            } else {
                storedNumberRepository.upsertBlockedPrefix(rawPrefix)
            }
            runOnUiThread {
                if (saved) {
                    input.text.clear()
                    spamRulesStatusView.text = if (allow) {
                        "Allowed prefix saved."
                    } else {
                        "Blocked prefix saved."
                    }
                } else {
                    spamRulesStatusView.text = "Use a prefix like +44 or +1555."
                }
            }
        }
    }

    private fun refreshBlockedNumbers() {
        databaseExecutor.execute {
            val entries = storedNumberRepository.blockedEntries()
            runOnUiThread { renderBlockedNumbers(entries) }
        }
    }

    private fun submitBlockedNumber() {
        val rawNumber = blockedNumberInput.text.toString()
        if (StoredNumberInput.normalizedOrNull(rawNumber) == null) {
            blockedNumberInput.error = "Use E.164 format, e.g. +15551234567"
            return
        }

        val entryBeingEdited = editingBlockedNumber
        databaseExecutor.execute {
            if (entryBeingEdited != null) {
                storedNumberRepository.deleteBlockedEntry(entryBeingEdited)
            }
            val saved = storedNumberRepository.upsertBlockedNumber(rawNumber)
            val entries = storedNumberRepository.blockedEntries()
            runOnUiThread {
                if (saved) {
                    clearBlockedNumberEditor()
                    blockedNumberStatusView.text = "Blocked number saved."
                } else {
                    blockedNumberStatusView.text = "Use E.164 format, e.g. +15551234567."
                }
                renderBlockedNumbers(entries)
            }
        }
    }

    private fun renderBlockedNumbers(entries: List<StoredNumberEntry>) {
        blockedNumberRows.removeAllViews()
        if (entries.isEmpty()) {
            blockedNumberStatusView.text = "No blocked numbers yet."
            return
        }

        blockedNumberStatusView.text = "${entries.size} blocked number${if (entries.size == 1) "" else "s"}."
        entries.forEach { entry ->
            blockedNumberRows.addView(createBlockedNumberRow(entry))
        }
    }

    private fun refreshScreenedCallLog() {
        databaseExecutor.execute {
            val entries = screenedCallLogRepository.recentEntries(limit = 20)
            runOnUiThread { renderScreenedCallLog(entries) }
        }
    }

    private fun renderScreenedCallLog(entries: List<ScreenedCallLogEntry>) {
        screenedCallLogRows.removeAllViews()
        if (entries.isEmpty()) {
            screenedCallLogStatusView.text = "No screened calls recorded yet."
            return
        }

        screenedCallLogStatusView.text = "Showing the latest ${entries.size} screened call${if (entries.size == 1) "" else "s"}."
        entries.forEach { entry ->
            screenedCallLogRows.addView(createScreenedCallLogRow(entry))
        }
    }

    private fun createScreenedCallLogRow(entry: ScreenedCallLogEntry): View =
        TextView(this).apply {
            val number = entry.rawNumber ?: "Unknown number"
            val decision = entry.decision.replace('_', ' ')
            val rule = entry.rule.replace('_', ' ')
            val timestamp = dateTimeFormat.format(Date(entry.screenedAtEpochMillis))
            text = "$timestamp\n$number - $decision ($rule)"
            textSize = 15f
            setTextColor(getColor(R.color.callshield_text_primary))
            setPadding(0, 8, 0, 8)
        }

    private fun createBlockedNumberRow(entry: StoredNumberEntry): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 8, 0, 8)

            val numberLabel = TextView(this@MainActivity).apply {
                text = entry.displayNumber.ifBlank { entry.normalizedNumber }
                textSize = 16f
                setTextColor(getColor(R.color.callshield_text_primary))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val editButton = Button(this@MainActivity).apply {
                text = "Edit"
                setOnClickListener { startEditingBlockedNumber(entry) }
            }
            val removeButton = Button(this@MainActivity).apply {
                text = "Remove"
                setOnClickListener { removeBlockedNumber(entry) }
            }

            addView(numberLabel)
            addView(editButton)
            addView(removeButton)
        }

    private fun startEditingBlockedNumber(entry: StoredNumberEntry) {
        editingBlockedNumber = entry
        blockedNumberInput.setText(entry.displayNumber.ifBlank { entry.normalizedNumber })
        blockedNumberActionButton.text = "Save"
        blockedNumberCancelButton.visibility = View.VISIBLE
        blockedNumberStatusView.text = "Editing ${entry.displayNumber.ifBlank { entry.normalizedNumber }}."
    }

    private fun clearBlockedNumberEditor() {
        editingBlockedNumber = null
        blockedNumberInput.text.clear()
        blockedNumberInput.error = null
        blockedNumberActionButton.text = "Add"
        blockedNumberCancelButton.visibility = View.GONE
    }

    private fun removeBlockedNumber(entry: StoredNumberEntry) {
        databaseExecutor.execute {
            storedNumberRepository.deleteBlockedEntry(entry)
            val entries = storedNumberRepository.blockedEntries()
            runOnUiThread {
                if (editingBlockedNumber?.normalizedNumber == entry.normalizedNumber) {
                    clearBlockedNumberEditor()
                }
                blockedNumberStatusView.text = "Blocked number removed."
                renderBlockedNumbers(entries)
            }
        }
    }

    companion object {
        private const val REQUEST_SCREENING_ROLE = 1
    }
}
