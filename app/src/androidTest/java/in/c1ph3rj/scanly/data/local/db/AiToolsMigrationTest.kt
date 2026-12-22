package `in`.c1ph3rj.scanly.data.local.db

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Schema 16 → 17 keeps AI tools apart from the filter. In-memory databases only. */
class AiToolsMigrationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var helper: SupportSQLiteOpenHelper
    private lateinit var db: SupportSQLiteDatabase

    @Before
    fun setUp() {
        helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(16) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        db = helper.writableDatabase
        // Only the columns the migration reads or writes matter.
        db.execSQL("CREATE TABLE `scan_pages` (`id` TEXT NOT NULL, `filterPreset` TEXT NOT NULL, `scanMode` TEXT NOT NULL DEFAULT 'document', PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE `documents` (`id` TEXT NOT NULL, `preferredFilterPreset` TEXT, PRIMARY KEY(`id`))")
        db.execSQL(
            "INSERT INTO scan_pages VALUES ('shadow', 'ai_shadow_free', 'document'), ('clean', 'ai_clean', 'book'), " +
                "('bw', 'ai_black_and_white', 'document'), ('card', 'ai_clean', 'id_card'), ('magic', 'magic_color', 'document')",
        )
        db.execSQL("INSERT INTO documents VALUES ('ai', 'ai_clean'), ('classic', 'grayscale'), ('none', NULL)")
        ScanlyDatabase.MIGRATION_16_17.migrate(db)
    }

    @After
    fun tearDown() = helper.close()

    @Test
    fun formerAiFiltersBecomeACleanupWithNoFilter() {
        assertEquals(
            listOf(
                "bw original black_and_white 1",
                "card original clean 0",
                "clean original clean 1",
                "magic magic_color off 0",
                "shadow original no_shadow 1",
            ),
            rows("SELECT id, filterPreset, aiCleanup, aiFlatten FROM scan_pages ORDER BY id"),
        )
        assertEquals(
            listOf("ai null", "classic grayscale", "none null"),
            rows("SELECT id, preferredFilterPreset FROM documents ORDER BY id"),
        )
    }

    @Test
    fun newColumnsMatchFreshInstall() {
        val fresh = androidx.room.Room.inMemoryDatabaseBuilder(context, ScanlyDatabase::class.java).build()
        try {
            for (name in listOf("aiCleanup", "aiFlatten")) {
                val query = "SELECT type, `notnull`, dflt_value FROM pragma_table_info('scan_pages') WHERE name = '$name'"
                assertEquals(name, 1, rows(query).size)
                assertEquals(name, rows(query, fresh.openHelper.writableDatabase), rows(query))
            }
        } finally {
            fresh.close()
        }
    }

    private fun rows(query: String, database: SupportSQLiteDatabase = db): List<String> =
        database.query(query).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add((0 until cursor.columnCount).joinToString(" ") { cursor.getString(it) ?: "null" })
            }
        }
}
