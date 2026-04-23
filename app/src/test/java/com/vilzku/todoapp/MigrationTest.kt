package com.vilzku.todoapp

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.vilzku.todoapp.data.TodoDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies that [TodoDatabase.MIGRATION_1_2] correctly adds the `createdAt` and
 * `completedAt` columns without dropping any pre-existing rows.
 *
 * Uses [MigrationTestHelper] which:
 *  - Creates the v1 schema from the exported JSON at `schemas/1.json`
 *  - Applies the migration
 *  - Validates the resulting schema against `schemas/2.json`
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        TodoDatabase::class.java,
    )

    @Test
    fun `migration 1 to 2 adds timestamp columns and preserves existing data`() {
        // Create the database at version 1 using the exported schema JSON, then
        // insert a row to prove existing data survives the migration.
        val db = helper.createDatabase(TEST_DB, 1)
        db.execSQL("INSERT INTO todo_items (text, status) VALUES ('existing task', 'ACTIVE')")
        db.close()

        // Apply MIGRATION_1_2 and validate the result against schemas/2.json.
        // validateDroppedTables = true ensures no table is accidentally removed.
        val migratedDb = helper.runMigrationsAndValidate(
            TEST_DB, 2, true, TodoDatabase.MIGRATION_1_2,
        )

        // Verify existing data is preserved and new columns carry correct defaults.
        val cursor = migratedDb.query(
            "SELECT text, status, createdAt, completedAt FROM todo_items",
        )
        assertTrue("Expected one row after migration", cursor.moveToFirst())
        assertEquals("existing task", cursor.getString(cursor.getColumnIndexOrThrow("text")))
        assertEquals("ACTIVE", cursor.getString(cursor.getColumnIndexOrThrow("status")))
        // createdAt DEFAULT 0 for rows that existed before the migration
        assertEquals(0L, cursor.getLong(cursor.getColumnIndexOrThrow("createdAt")))
        // completedAt DEFAULT NULL for rows that existed before the migration
        assertTrue(cursor.isNull(cursor.getColumnIndexOrThrow("completedAt")))
        cursor.close()
    }

    companion object {
        private const val TEST_DB = "migration-test"
    }
}
