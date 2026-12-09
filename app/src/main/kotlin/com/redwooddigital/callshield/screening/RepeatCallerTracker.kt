package com.redwooddigital.callshield.screening

import android.content.Context
import androidx.core.content.edit

/**
 * Thin SharedPreferences store for [RepeatCallerPolicy]. Survives the screening
 * service being torn down between the first and second call. Holds at most a few
 * numbers for three minutes, on this phone only.
 */
class RepeatCallerTracker(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isRepeat(rawNumber: String?, nowMillis: Long): Boolean {
        val key = RepeatCallerPolicy.keyFor(rawNumber) ?: return false
        val last = prefs.getLong(key, -1L).takeIf { it >= 0 }
        return RepeatCallerPolicy.isRepeat(last, nowMillis)
    }

    fun record(rawNumber: String?, decision: BlockDecision, nowMillis: Long) {
        val current = prefs.all.mapNotNull { (k, v) -> (v as? Long)?.let { k to it } }.toMap()
        val next = RepeatCallerPolicy.nextState(current, rawNumber, decision, nowMillis)
        if (next == current) return
        prefs.edit {
            clear()
            next.forEach { (k, v) -> putLong(k, v) }
        }
    }

    companion object {
        private const val PREFS_NAME = "repeat_callers"
    }
}
