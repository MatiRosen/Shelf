package com.rosenlabs.shelf

import android.content.Context
import androidx.room.Room
import org.json.JSONObject
import org.junit.Assert.assertTrue
import java.io.File

/**
 * Databases for the migration tests. Room's `MigrationTestHelper` reads the exported schemas from the test's assets,
 * but Robolectric only sees the app's own assets, and the schemas do not belong in the APK. So an old database is
 * built here from its exported `<version>.json`, and the app's builder migrates it: Room then checks the result
 * against the latest schema, and a table that does not match fails with "Migration didn't properly handle".
 */
class MigrationTestDatabase(private val context: Context, private val name: String = "migration-test.db") {

    /** The database at [version], built from its exported tables and indices, holding the rows [inserts] add. */
    fun create(version: Int, vararg inserts: String) {
        val schema = JSONObject(File(SCHEMAS, "$version.json").readText()).getJSONObject("database")
        val entities = schema.getJSONArray("entities")
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
            for (index in 0 until entities.length()) {
                val entity = entities.getJSONObject(index)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace(TABLE_NAME, table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (position in 0 until indices.length()) {
                    db.execSQL(indices.getJSONObject(position).getString("createSql").replace(TABLE_NAME, table))
                }
            }
            inserts.forEach(db::execSQL)
            db.version = version
        }
    }

    /** The first row of [sql], read after the app's builder migrated the database to the latest version. */
    fun queryMigrated(sql: String): List<String> {
        val database = Room.databaseBuilder(context, ShelfDatabase::class.java, name)
            .addShelfMigrations()
            .build()
        try {
            database.openHelper.writableDatabase.query(sql).use { cursor ->
                assertTrue(cursor.moveToFirst())
                return (0 until cursor.columnCount).map { cursor.getString(it) }
            }
        } finally {
            database.close()
        }
    }

    fun delete() {
        context.deleteDatabase(name)
    }

    private companion object {
        const val SCHEMAS = "schemas/com.rosenlabs.shelf.ShelfDatabase"
        const val TABLE_NAME = "\${TABLE_NAME}"
    }
}
