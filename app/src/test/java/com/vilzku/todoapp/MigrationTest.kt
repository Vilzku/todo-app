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
 * Verifies database migrations run correctly and preserve existing data.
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
        val db = helper.createDatabase(TEST_DB, 1)
        db.execSQL("INSERT INTO todo_items (text, status) VALUES ('existing task', 'ACTIVE')")
        db.close()

        val migratedDb = helper.runMigrationsAndValidate(
            TEST_DB, 2, true, TodoDatabase.MIGRATION_1_2,
        )

        val cursor = migratedDb.query(
            "SELECT text, status, createdAt, completedAt FROM todo_items",
        )
        assertTrue("Expected one row after migration", cursor.moveToFirst())
        assertEquals("existing task", cursor.getString(cursor.getColumnIndexOrThrow("text")))
        assertEquals("ACTIVE", cursor.getString(cursor.getColumnIndexOrThrow("status")))
        assertEquals(0L, cursor.getLong(cursor.getColumnIndexOrThrow("createdAt")))
        assertTrue(cursor.isNull(cursor.getColumnIndexOrThrow("completedAt")))
        cursor.close()
    }

    @Test
    fun `migration 2 to 3 adds activeFrom and deadline columns and preserves existing rows`() {
        // Create v2 schema and insert a row to prove existing data survives.
        val db = helper.createDatabase(TEST_DB, 2)
        db.execSQL(
            "INSERT INTO todo_items (text, status, createdAt) VALUES ('existing task', 'ACTIVE', 1000)"
        )
        db.close()

        // Apply MIGRATION_2_3 and validate against schemas/3.json.
        val migratedDb = helper.runMigrationsAndValidate(
            TEST_DB, 3, true, TodoDatabase.MIGRATION_2_3,
        )

        val cursor = migratedDb.query(
            "SELECT text, status, activeFrom, deadline FROM todo_items",
        )
        assertTrue("Expected one row after migration", cursor.moveToFirst())
        assertEquals("existing task", cursor.getString(cursor.getColumnIndexOrThrow("text")))
        assertEquals("ACTIVE", cursor.getString(cursor.getColumnIndexOrThrow("status")))
        // New columns should be NULL for existing rows
        assertTrue("activeFrom should be NULL for existing rows",
            cursor.isNull(cursor.getColumnIndexOrThrow("activeFrom")))
        assertTrue("deadline should be NULL for existing rows",
            cursor.isNull(cursor.getColumnIndexOrThrow("deadline")))
        cursor.close()
    }

    companion object {
        private const val TEST_DB = "migration-test"
    }
}
