package com.redwooddigital.callshield.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.util.Log
import com.redwooddigital.callshield.screening.BlockDecider

/**
 * Reads phone numbers from the user's contacts to support contacts-only
 * (allowlist) screening mode.
 *
 * Designed for GrapheneOS: under Contact Scopes the contact set may be empty or
 * partial, and the user may grant no READ_CONTACTS permission at all. Every one
 * of those cases is handled by returning an empty set — contacts are NEVER
 * required and a failure here never crashes screening. Offline; no network.
 */
class ContactNumberSource(context: Context) {

    private val appContext = context.applicationContext

    /** Normalized contact numbers, or an empty set if none are readable. */
    fun normalizedContactNumbers(): Set<String> {
        if (!hasContactsPermission()) return emptySet()
        return runCatching { queryNumbers() }
            .getOrElse { error ->
                Log.w(TAG, "Unable to read contacts; treating as no contacts", error)
                emptySet()
            }
    }

    private fun hasContactsPermission(): Boolean =
        appContext.checkSelfPermission(Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    private fun queryNumbers(): Set<String> {
        val numbers = mutableSetOf<String>()
        appContext.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            null,
            null,
            null,
        )?.use { cursor ->
            val numberIndex =
                cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            if (numberIndex < 0) return emptySet()
            while (cursor.moveToNext()) {
                val raw = cursor.getString(numberIndex) ?: continue
                val normalized = BlockDecider.normalize(raw)
                if (normalized.isNotEmpty()) numbers.add(normalized)
            }
        }
        return numbers
    }

    private companion object {
        const val TAG = "ContactNumberSource"
    }
}
