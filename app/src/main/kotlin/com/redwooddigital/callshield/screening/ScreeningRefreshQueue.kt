package com.redwooddigital.callshield.screening

import java.util.concurrent.ExecutorService
import java.util.concurrent.TimeUnit

internal class ScreeningRefreshQueue(
    private val executor: ExecutorService,
) {
    fun refreshAsync(refresh: () -> Boolean) {
        executor.execute {
            refresh()
        }
    }

    fun refreshBlocking(timeoutMillis: Long? = null, refresh: () -> Boolean): Boolean {
        val future = executor.submit<Boolean> {
            refresh()
        }
        return if (timeoutMillis == null) {
            future.get()
        } else {
            future.get(timeoutMillis, TimeUnit.MILLISECONDS)
        }
    }
}
