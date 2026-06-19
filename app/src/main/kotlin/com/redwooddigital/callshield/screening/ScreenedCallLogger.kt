package com.redwooddigital.callshield.screening

import android.content.Context
import android.util.Log
import com.redwooddigital.callshield.data.CallShieldDatabase
import com.redwooddigital.callshield.data.ScreenedCallLogRepository
import java.util.concurrent.Executors

object ScreenedCallLogger {
    private const val TAG = "ScreenedCallLogger"

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "callshield-call-log").apply {
            isDaemon = true
        }
    }

    fun recordAsync(
        context: Context,
        rawNumber: String?,
        flags: ScreeningResponseFlags,
        rule: BlockRule = BlockRule.NUMBER_LIST,
    ) {
        val pending = ScreenedCallLogPolicy.pendingLog(
            rawNumber = rawNumber,
            flags = flags,
            rule = rule,
            nowEpochMillis = System.currentTimeMillis(),
        ) ?: return
        val appContext = context.applicationContext

        executor.execute {
            runCatching {
                ScreenedCallLogRepository(
                    CallShieldDatabase.getInstance(appContext).screenedCallLogDao()
                ).record(pending)
            }.onFailure { error ->
                Log.w(TAG, "Unable to record screened call", error)
            }
        }
    }
}
