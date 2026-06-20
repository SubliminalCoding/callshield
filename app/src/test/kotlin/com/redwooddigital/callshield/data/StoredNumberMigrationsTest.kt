package com.redwooddigital.callshield.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class StoredNumberMigrationsTest {
    @Test
    fun labelMigrationIsAdditiveNullableColumn() {
        val sql = StoredNumberMigrations.ADD_LABEL_COLUMN_SQL

        assertEquals("ALTER TABLE `stored_number_entries` ADD COLUMN `label` TEXT", sql)
        assertFalse(sql.contains("NOT NULL", ignoreCase = true))
        assertFalse(sql.contains("DROP", ignoreCase = true))
    }
}
