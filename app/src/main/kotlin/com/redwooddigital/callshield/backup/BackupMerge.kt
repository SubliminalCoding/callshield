package com.redwooddigital.callshield.backup

import com.redwooddigital.callshield.screening.BlockDecider

/** Outcome of merging an imported backup into the existing rules. */
data class MergeResult(
    val merged: List<BackupEntry>,
    val added: List<BackupEntry>,
    val skipped: List<BackupEntry>,
)

/**
 * Merges imported entries into existing ones, deduping on (list type + the
 * BlockDecider-normalized number) so "(555) 123-4567" and "+1 555 123 4567" are
 * treated as the same line. Reuses [BlockDecider.normalize] rather than
 * re-deriving matching, so import dedupe and live blocking stay consistent.
 */
object BackupMerge {

    private fun key(entry: BackupEntry): Pair<String, String> =
        entry.listType to BlockDecider.normalize(entry.normalizedNumber)

    fun merge(existing: List<BackupEntry>, incoming: List<BackupEntry>): MergeResult {
        val seen = existing.mapTo(mutableSetOf()) { key(it) }
        val added = ArrayList<BackupEntry>()
        val skipped = ArrayList<BackupEntry>()
        for (entry in incoming) {
            val k = key(entry)
            if (k.second.isEmpty() || k in seen) {
                skipped.add(entry)
            } else {
                seen.add(k)
                added.add(entry)
            }
        }
        return MergeResult(
            merged = existing + added,
            added = added,
            skipped = skipped,
        )
    }
}
