package com.redwooddigital.callshield

import android.app.Activity
import android.app.role.RoleManager
import android.os.Bundle
import android.widget.TextView

/**
 * Baseline entry point. Requests the CALL_SCREENING role so CallShield's
 * [com.redwooddigital.callshield.screening.CallShieldScreeningService] can
 * intercept incoming calls in THIS profile.
 *
 * GrapheneOS note: the role is per-profile. To cover both owner and secondary
 * profiles, the user installs CallShield and grants the role in each profile
 * they answer calls from (screening only fires while a profile is foreground).
 *
 * The swarm replaces this placeholder UI with the real blocklist management
 * screens (see beads).
 */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val status = TextView(this).apply {
            text = "CallShield\n\nCall screening baseline.\nGrant the screening role when prompted."
            textSize = 18f
            setPadding(48, 96, 48, 48)
        }
        setContentView(status)
        maybeRequestScreeningRole()
    }

    private fun maybeRequestScreeningRole() {
        val roleManager = getSystemService(RoleManager::class.java) ?: return
        if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        ) {
            val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
            startActivityForResult(intent, REQUEST_SCREENING_ROLE)
        }
    }

    companion object {
        private const val REQUEST_SCREENING_ROLE = 1
    }
}
