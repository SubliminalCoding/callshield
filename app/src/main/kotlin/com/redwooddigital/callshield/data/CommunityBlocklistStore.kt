package com.redwooddigital.callshield.data

import android.content.Context
import android.util.Log
import java.io.File

/**
 * Persists an opt-in, user-imported community blocklist as a local file.
 *
 * Offline by design: the user supplies the list (a file they chose), and
 * matching is done locally by folding these numbers into the screening
 * decision (see ScreeningRulesRefresher). There is NO automatic network fetch.
 * Numbers are stored already-normalized, one per line.
 */
class CommunityBlocklistStore internal constructor(
    private val file: File,
) {

    constructor(context: Context) : this(File(context.applicationContext.filesDir, FILE_NAME))

    /**
     * Merge a provider's list text into the stored set.
     * @return the number of entries newly added (0 if nothing new or on error).
     */
    fun import(rawText: String): Int {
        val existing = currentNumbers()
        val added = CommunityBlocklistParser.parse(rawText) - existing
        if (added.isEmpty()) return 0
        return if (writeNumbers(existing + added)) added.size else 0
    }

    /** The currently imported community-blocked numbers (empty if none / unreadable). */
    fun currentNumbers(): Set<String> =
        runCatching {
            if (!file.exists()) return emptySet()
            file.readLines().mapNotNullTo(mutableSetOf()) { it.trim().ifEmpty { null } }
        }.getOrElse { error ->
            warn("Unable to read community blocklist; treating as empty", error)
            emptySet()
        }

    /** Forget the imported list entirely. */
    fun clear() {
        runCatching { if (file.exists()) file.delete() }
            .onFailure { error -> warn("Unable to clear community blocklist", error) }
    }

    private fun writeNumbers(numbers: Set<String>): Boolean {
        return runCatching { file.writeText(numbers.joinToString("\n")) }
            .onFailure { error -> warn("Unable to persist community blocklist", error) }
            .isSuccess
    }

    private fun warn(message: String, error: Throwable) {
        runCatching { Log.w(TAG, message, error) }
    }

    private companion object {
        const val FILE_NAME = "community_blocklist.txt"
        const val TAG = "CommunityBlocklistStore"
    }
}
