package `in`.c1ph3rj.scanly.data.local.db

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Schema 15 → 16 adds text straightening and show-through removal: existing pages keep both off. In-memory databases only. */
class PageCleanupMigrationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var helper: SupportSQLiteOpenHelper
    private lateinit var db: SupportSQLiteDatabase

    @Before
    fun setUp() {
        helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(15) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        db = helper.writableDatabase
        // Only the changed table matters; the rest of schema 15 is unchanged.
        db.execSQL("CREATE TABLE `scan_pages` (`id` TEXT NOT NULL, `filterIntensity` REAL NOT NULL DEFAULT 1, PRIMARY KEY(`id`))")
        db.execSQL("INSERT INTO scan_pages (id) VALUES ('p1')")
    }

    @After
    fun tearDown() = helper.close()

    @Test
    fun existingPagesKeepBothOff() {
        ScanlyDatabase.MIGRATION_15_16.migrate(db)

        val values = db.query("SELECT straightenText, removeShowThrough FROM scan_pages WHERE id = 'p1'").use {
            it.moveToFirst()
            it.getInt(0) to it.getInt(1)
        }
        assertEquals(0 to 0, values)
    }

    @Test
    fun newColumnsMatchFreshInstall() {
        ScanlyDatabase.MIGRATION_15_16.migrate(db)

        val fresh = androidx.room.Room.inMemoryDatabaseBuilder(context, ScanlyDatabase::class.java).build()
        try {
            NEW_COLUMNS.forEach { name ->
                assertEquals(name, column(fresh.openHelper.writableDatabase, name), column(db, name))
            }
        } finally {
            fresh.close()
        }
    }

    /** Type, NOT NULL flag and default of a column, as SQLite reports them. */
    private fun column(database: SupportSQLiteDatabase, name: String): List<String> =
        database.query("PRAGMA table_info(`scan_pages`)").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    if (cursor.getString(cursor.getColumnIndexOrThrow("name")) == name) {
                        add(cursor.getString(cursor.getColumnIndexOrThrow("type")))
                        add(cursor.getInt(cursor.getColumnIndexOrThrow("notnull")).toString())
                        add(cursor.getString(cursor.getColumnIndexOrThrow("dflt_value")))
                    }
                }
            }
        }

    private companion object {
        val NEW_COLUMNS = listOf("straightenText", "removeShowThrough")
    }
}
