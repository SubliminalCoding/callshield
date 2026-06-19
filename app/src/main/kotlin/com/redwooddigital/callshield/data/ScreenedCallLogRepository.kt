package com.redwooddigital.callshield.data

import com.redwooddigital.callshield.screening.PendingScreenedCallLog

class ScreenedCallLogRepository(
    private val dao: ScreenedCallLogDao,
) {
    fun record(pending: PendingScreenedCallLog) {
        dao.insert(
            ScreenedCallLogEntry(
                rawNumber = pending.rawNumber,
                normalizedNumber = pending.normalizedNumber,
                screenedAtEpochMillis = pending.screenedAtEpochMillis,
                decision = pending.decision,
                rule = pending.rule,
                skipCallLog = pending.skipCallLog,
            )
        )
    }

    fun recentEntries(limit: Int = 50): List<ScreenedCallLogEntry> =
        dao.recentEntries(limit)

    fun deleteAll() {
        dao.deleteAll()
    }
}
