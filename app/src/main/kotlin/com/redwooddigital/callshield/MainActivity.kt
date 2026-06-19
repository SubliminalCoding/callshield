package com.redwooddigital.callshield

import android.app.Activity
import android.app.role.RoleManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.redwooddigital.callshield.role.ScreeningRoleOnboarding
import com.redwooddigital.callshield.role.ScreeningRoleState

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
    private var roleRequestDenied = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(createContentView())
        refreshRoleState()
    }

    override fun onResume() {
        super.onResume()
        if (::titleView.isInitialized) {
            refreshRoleState()
        }
    }

    @Deprecated("startActivityForResult is sufficient for this minSdk 29 baseline.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_SCREENING_ROLE) {
            roleRequestDenied = !isScreeningRoleHeld()
            refreshRoleState()
        }
    }

    private fun createContentView(): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)

            titleView = TextView(this@MainActivity).apply {
                textSize = 24f
            }
            bodyView = TextView(this@MainActivity).apply {
                textSize = 16f
                setPadding(0, 24, 0, 24)
            }
            requestRoleButton = Button(this@MainActivity).apply {
                setOnClickListener { requestScreeningRole() }
            }
            profileGuidanceView = TextView(this@MainActivity).apply {
                textSize = 15f
                setPadding(0, 32, 0, 0)
            }

            addView(titleView)
            addView(bodyView)
            addView(requestRoleButton)
            addView(profileGuidanceView)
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

    companion object {
        private const val REQUEST_SCREENING_ROLE = 1
    }
}
