package com.redwooddigital.callshield.ui.backup

internal data class BackupPendingImportState(
    val modeName: String,
    val pendingImportUriString: String?,
) {
    val isImporting: Boolean
        get() = modeName == MODE_IMPORT

    fun withSelectedImport(uriString: String): BackupPendingImportState =
        BackupPendingImportState(modeName = MODE_IMPORT, pendingImportUriString = uriString)

    fun cleared(): BackupPendingImportState =
        none()

    companion object {
        const val MODE_NONE = "NONE"
        const val MODE_EXPORT = "EXPORT"
        const val MODE_IMPORT = "IMPORT"

        fun none(): BackupPendingImportState =
            BackupPendingImportState(modeName = MODE_NONE, pendingImportUriString = null)

        fun export(): BackupPendingImportState =
            BackupPendingImportState(modeName = MODE_EXPORT, pendingImportUriString = null)
    }
}
