package `in`.c1ph3rj.scanly.data.local.db

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Schema 14 → 15 adds `scan_pages.filterAiSharpen`: existing pages keep it off. In-memory databases only. */
class AiSharpenMigrationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var helper: SupportSQLiteOpenHelper
    private lateinit var db: SupportSQLiteDatabase

    @Before
    fun setUp() {
        helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(14) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        db = helper.writableDatabase
        // Only the changed table matters; the rest of schema 14 is unchanged.
        db.execSQL("CREATE TABLE `scan_pages` (`id` TEXT NOT NULL, `filterIntensity` REAL NOT NULL DEFAULT 1, PRIMARY KEY(`id`))")
        db.execSQL("INSERT INTO scan_pages (id) VALUES ('p1')")
    }

    @After
    fun tearDown() = helper.close()

    @Test
    fun existingPagesKeepAiSharpenOff() {
        ScanlyDatabase.MIGRATION_14_15.migrate(db)

        val value = db.query("SELECT filterAiSharpen FROM scan_pages WHERE id = 'p1'").use {
            it.moveToFirst()
            it.getInt(0)
        }
        assertEquals(0, value)
    }

    @Test
    fun newColumnMatchesFreshInstall() {
        ScanlyDatabase.MIGRATION_14_15.migrate(db)

        val fresh = androidx.room.Room.inMemoryDatabaseBuilder(context, ScanlyDatabase::class.java).build()
        try {
            assertEquals(column(fresh.openHelper.writableDatabase), column(db))
        } finally {
            fresh.close()
        }
    }

    /** Type, NOT NULL flag and default of the new column, as SQLite reports them. */
    private fun column(database: SupportSQLiteDatabase): List<String> =
        database.query("PRAGMA table_info(`scan_pages`)").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    if (cursor.getString(cursor.getColumnIndexOrThrow("name")) == "filterAiSharpen") {
                        add(cursor.getString(cursor.getColumnIndexOrThrow("type")))
                        add(cursor.getInt(cursor.getColumnIndexOrThrow("notnull")).toString())
                        add(cursor.getString(cursor.getColumnIndexOrThrow("dflt_value")))
                    }
                }
            }
        }
}
