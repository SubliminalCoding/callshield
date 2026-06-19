package com.redwooddigital.callshield.screening

import android.content.Context
import android.os.Looper
import android.util.Log
import com.redwooddigital.callshield.data.StoredNumberRepositories
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

object ScreeningRulesRefresher {
    private const val TAG = "ScreeningRulesRefresher"
    private const val REFRESH_TIMEOUT_MILLIS = 2_000L

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "callshield-rules-refresh").apply {
            isDaemon = true
        }
    }

    fun refreshAsync(context: Context) {
        val appContext = context.applicationContext
        executor.execute {
            refreshFromStorage(appContext)
        }
    }

    fun refreshBlocking(context: Context): Boolean {
        val appContext = context.applicationContext
        if (Looper.myLooper() != Looper.getMainLooper()) {
            return refreshFromStorage(appContext)
        }

        return runCatching {
            executor.submit<Boolean> {
                refreshFromStorage(appContext)
            }.get(REFRESH_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
        }.getOrElse { error ->
            Log.w(TAG, "Timed out refreshing screening rules; using cached rules", error)
            false
        }
    }

    private fun refreshFromStorage(context: Context): Boolean =
        runCatching {
            val ruleSets = StoredNumberRepositories.forContext(context).currentRuleSets()
            BlockDecider.replaceRuleSets(ruleSets)
            true
        }.getOrElse { error ->
            Log.w(TAG, "Unable to refresh screening rules; using cached rules", error)
            false
        }
}
