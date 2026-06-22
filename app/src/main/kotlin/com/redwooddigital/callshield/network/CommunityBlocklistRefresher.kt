package com.redwooddigital.callshield.network

import android.content.Context
import android.util.Log
import com.redwooddigital.callshield.data.CommunityBlocklistStore
import com.redwooddigital.callshield.data.CommunitySourceSettings
import com.redwooddigital.callshield.screening.ScreeningRulesRefresher
import java.net.HttpURLConnection
import java.net.URL

/**
 * Optional, **explicitly user-triggered** refresh of the community blocklist
 * over the network.
 *
 * Offline-first contract (see AGENTS.md): nothing here ever runs on its own.
 * There is no background sync, no auto-fetch on launch — a refresh happens only
 * when the user asks for one. The app stays fully functional with INTERNET
 * denied (GrapheneOS network toggle): a denied/absent network simply yields a
 * [RefreshResult.Failed]. The fetched list is matched entirely locally via
 * [CommunityBlocklistStore].
 *
 * Network I/O is blocking — call [refreshFrom]/[refreshConfigured] off the main
 * thread.
 */
class CommunityBlocklistRefresher(context: Context) {

    private val appContext = context.applicationContext

    /** Refresh from the user's configured source URL, if any. */
    fun refreshConfigured(): RefreshResult {
        val url = CommunitySourceSettings(appContext).sourceUrl()
            ?: return RefreshResult.NoSourceConfigured
        return refreshFrom(url)
    }

    /** Download [url] and merge it into the local community blocklist. */
    fun refreshFrom(url: String): RefreshResult {
        if (!BlocklistSourceUrl.isAllowed(url)) return RefreshResult.InvalidUrl

        return runCatching {
            val body = download(url)
            val added = CommunityBlocklistStore(appContext).import(body)
            if (!ScreeningRulesRefresher.refreshBlocking(appContext)) {
                return RefreshResult.Failed("Downloaded list was saved but screening rules could not be refreshed.")
            }
            RefreshResult.Success(addedCount = added)
        }.getOrElse { error ->
            Log.w(TAG, "Community blocklist refresh failed", error)
            RefreshResult.Failed(error.message ?: error.javaClass.simpleName)
        }
    }

    private fun download(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MILLIS
            readTimeout = READ_TIMEOUT_MILLIS
            instanceFollowRedirects = true
        }
        try {
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                throw java.io.IOException("Unexpected HTTP status $code")
            }
            return connection.inputStream.bufferedReader().use { reader ->
                val buffer = StringBuilder()
                val chunk = CharArray(8 * 1024)
                var read = reader.read(chunk)
                while (read >= 0) {
                    buffer.append(chunk, 0, read)
                    if (buffer.length > MAX_BYTES) {
                        throw java.io.IOException("Community blocklist exceeds $MAX_BYTES-char limit")
                    }
                    read = reader.read(chunk)
                }
                buffer.toString()
            }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TAG = "CommunityBlocklistRefresher"
        const val CONNECT_TIMEOUT_MILLIS = 10_000
        const val READ_TIMEOUT_MILLIS = 15_000
        const val MAX_BYTES = 5 * 1024 * 1024 // 5M chars — generous for a number list, bounds memory
    }
}

/** Outcome of a user-triggered community-blocklist refresh. */
sealed interface RefreshResult {
    /** [addedCount] new numbers were merged into the local blocklist. */
    data class Success(val addedCount: Int) : RefreshResult

    /** No source URL has been configured yet. */
    data object NoSourceConfigured : RefreshResult

    /** The configured/supplied URL is not an acceptable https source. */
    data object InvalidUrl : RefreshResult

    /** The download failed (no network, INTERNET denied, bad status, too large…). */
    data class Failed(val message: String) : RefreshResult
}
