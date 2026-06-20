package com.redwooddigital.callshield.screening

import android.content.Context
import android.os.Looper
import android.util.Log
import com.redwooddigital.callshield.data.CallHandlingSettingsRepository
import com.redwooddigital.callshield.data.CommunityBlocklistStore
import com.redwooddigital.callshield.data.ContactNumberSource
import com.redwooddigital.callshield.data.ScreeningModeSettings
import com.redwooddigital.callshield.data.StoredNumberRepositories
import java.util.concurrent.Executors

object ScreeningRulesRefresher {
    private const val TAG = "ScreeningRulesRefresher"

    // Within Android's 5s screening budget. Cold-start DB open + first query can
    // exceed 2s, which previously yielded EMPTY rules -> the call was allowed.
    private const val REFRESH_TIMEOUT_MILLIS = 4_000L

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "callshield-rules-refresh").apply {
            isDaemon = true
        }
    }
    private val refreshQueue = ScreeningRefreshQueue(executor)

    fun refreshAsync(context: Context) {
        val appContext = context.applicationContext
        refreshQueue.refreshAsync {
            refreshFromStorage(appContext)
        }
    }

    fun refreshBlocking(context: Context): Boolean {
        val appContext = context.applicationContext
        if (Looper.myLooper() != Looper.getMainLooper()) {
            return runCatching {
                refreshQueue.refreshBlocking {
                    refreshFromStorage(appContext)
                }
            }.getOrElse { error ->
                Log.w(TAG, "Unable to refresh screening rules; using cached rules", error)
                false
            }
        }

        return runCatching {
            refreshQueue.refreshBlocking(REFRESH_TIMEOUT_MILLIS) {
                refreshFromStorage(appContext)
            }
        }.getOrElse { error ->
            Log.w(TAG, "Timed out refreshing screening rules; using cached rules", error)
            false
        }
    }

    private fun refreshFromStorage(context: Context): Boolean =
        runCatching {
            val base = StoredNumberRepositories.forContext(context).currentRuleSets()
            val contactsOnly = ScreeningModeSettings(context).isContactsOnlyMode()
            val settings = CallHandlingSettingsRepository(context).currentSettings()
            // Only read contacts for rules that need contact membership, so we
            // avoid the contacts provider unless the user opted into such a rule.
            val contacts =
                if (contactsOnly || settings.quietHoursSchedule.blocksNonContacts) {
                    ContactNumberSource(context).normalizedContactNumbers()
                } else {
                    emptySet()
                }
            // Fold any opt-in, user-imported community blocklist into the block
            // set; matching stays entirely local.
            val community = CommunityBlocklistStore(context).currentNumbers()
            val ruleSets = base.copy(
                blockedNumbers = base.blockedNumbers + community,
                contactsOnlyMode = contactsOnly,
                contactNumbers = contacts,
            )
            ScreeningRuleCache.replace(ruleSets)
            true
        }.getOrElse { error ->
            Log.w(TAG, "Unable to refresh screening rules; using cached rules", error)
            false
        }
}
