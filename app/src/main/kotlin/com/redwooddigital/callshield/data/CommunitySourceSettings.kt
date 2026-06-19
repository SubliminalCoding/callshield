package com.redwooddigital.callshield.data

import android.content.Context

/**
 * Persists the user-configured community-blocklist source URL used by the
 * optional, user-triggered network refresh. Local SharedPreferences only; the
 * URL is never contacted automatically — only when the user explicitly asks for
 * a refresh.
 */
class CommunitySourceSettings(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** The configured source URL, or null if the user has not set one. */
    fun sourceUrl(): String? = prefs.getString(KEY_SOURCE_URL, null)?.ifBlank { null }

    fun setSourceUrl(url: String) {
        prefs.edit().putString(KEY_SOURCE_URL, url.trim()).apply()
    }

    fun clearSourceUrl() {
        prefs.edit().remove(KEY_SOURCE_URL).apply()
    }

    companion object {
        private const val PREFS_NAME = "community_source_settings"
        private const val KEY_SOURCE_URL = "source_url"
    }
}
