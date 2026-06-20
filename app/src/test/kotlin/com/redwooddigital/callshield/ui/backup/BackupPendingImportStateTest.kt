package com.redwooddigital.callshield.ui.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPendingImportStateTest {
    @Test
    fun selectedImportUriSurvivesSaveableRoundTrip() {
        val selected = BackupPendingImportState.none()
            .withSelectedImport("content://callshield-test/backup.csb")

        val restored = BackupPendingImportState(
            modeName = selected.modeName,
            pendingImportUriString = selected.pendingImportUriString,
        )

        assertTrue(restored.isImporting)
        assertEquals("content://callshield-test/backup.csb", restored.pendingImportUriString)
    }
}
