package com.redwooddigital.callshield.ui.backup

data class BackupImportUiResult(
    val message: String,
    val shouldRefreshAppState: Boolean,
) {
    companion object {
        fun success(message: String): BackupImportUiResult =
            BackupImportUiResult(message = message, shouldRefreshAppState = true)

        fun failure(message: String): BackupImportUiResult =
            BackupImportUiResult(message = message, shouldRefreshAppState = false)
    }
}
