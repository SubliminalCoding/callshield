package com.redwooddigital.callshield.data

object StoredNumberMigrations {
    const val ADD_LABEL_COLUMN_SQL =
        "ALTER TABLE `stored_number_entries` ADD COLUMN `label` TEXT"
}
