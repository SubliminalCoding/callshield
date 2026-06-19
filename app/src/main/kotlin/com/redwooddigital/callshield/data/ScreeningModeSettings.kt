package com.redwooddigital.callshield.data

import android.content.Context

/**
 * Persists the opt-in "contacts-only" (allowlist) screening mode toggle.
 *
 * Local SharedPreferences only — offline, no network. Kept separate from
 * call-handling settings (reject/silence) so the two features evolve
 * independently and own distinct files.
 */
class ScreeningModeSettings(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isContactsOnlyMode(): Boolean = prefs.getBoolean(KEY_CONTACTS_ONLY, false)

    fun setContactsOnlyMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CONTACTS_ONLY, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "screening_mode_settings"
        private const val KEY_CONTACTS_ONLY = "contacts_only_mode"
    }
}
