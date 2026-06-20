package com.redwooddigital.callshield.ui.backup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupImportUiResultTest {
    @Test
    fun successfulImportRequestsSharedStateRefresh() {
        val result = BackupImportUiResult.success("Imported 2 rules.")

        assertTrue(result.shouldRefreshAppState)
    }

    @Test
    fun failedImportDoesNotRequestSharedStateRefresh() {
        val result = BackupImportUiResult.failure("Couldn't import that file.")

        assertFalse(result.shouldRefreshAppState)
    }
}
