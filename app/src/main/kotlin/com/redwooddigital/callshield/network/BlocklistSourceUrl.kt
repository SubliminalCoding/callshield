package com.redwooddigital.callshield.network

import java.net.URI

/**
 * Validation for a user-configured community-blocklist source URL.
 *
 * Pure (uses only java.net.URI from the JVM stdlib) so it is unit-testable.
 * Only https is accepted: the refresh is an outward network leg, so we require
 * transport security and reject anything else (http, file, ftp, data, blanks).
 */
object BlocklistSourceUrl {

    fun isAllowed(url: String): Boolean =
        runCatching {
            val uri = URI(url.trim())
            uri.scheme?.lowercase() == "https" && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
}
