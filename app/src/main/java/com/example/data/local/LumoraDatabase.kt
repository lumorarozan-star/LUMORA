package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

import com.example.data.insights.ReadingInsightsDao
import com.example.data.insights.ReadingSessionEntity
import com.example.data.religious.ReligiousDao
import com.example.data.religious.ScriptureBookmarkEntity
import com.example.data.religious.ScripturePreferenceEntity
import com.example.data.religious.ScriptureProgressEntity

@Database(
    entities = [
        CategoryEntity::class,
        BookEntity::class,
        ChapterEntity::class,
        BookmarkEntity::class,
        ReadingModeProgressEntity::class,
        ReviewAuditEntity::class,
        ScriptureProgressEntity::class,
        ScriptureBookmarkEntity::class,
        ScripturePreferenceEntity::class,
        ReadingSessionEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class LumoraDatabase : RoomDatabase() {
    abstract fun lumoraDao(): LumoraDao
    abstract fun religiousDao(): ReligiousDao
    abstract fun readingInsightsDao(): ReadingInsightsDao

    companion object {
        @Volatile
        private var INSTANCE: LumoraDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN coverImagePath TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN isPublished INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE books ADD COLUMN contentSourceType TEXT NOT NULL DEFAULT 'METADATA_ONLY'")
                db.execSQL("ALTER TABLE books ADD COLUMN attributionText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE books ADD COLUMN rightsVerified INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE books ADD COLUMN hasCompleteContent INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE books ADD COLUMN assetPath TEXT")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS chapters (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        bookId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        parentChapterId INTEGER,
                        orderIndex INTEGER NOT NULL,
                        contentFormat TEXT NOT NULL,
                        body TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(bookId) REFERENCES books(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_chapters_bookId ON chapters(bookId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_chapters_orderIndex ON chapters(orderIndex)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN hinglishAssetPath TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN hasCompleteHinglish INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE books ADD COLUMN hinglishTotalPages INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE books ADD COLUMN lastReadPageHinglish INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE books ADD COLUMN lastChapterIndexHinglish INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE books ADD COLUMN lastReadAtHinglish INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE books ADD COLUMN preferredLanguage TEXT NOT NULL DEFAULT 'ENGLISH'")
                db.execSQL("ALTER TABLE bookmarks ADD COLUMN language TEXT NOT NULL DEFAULT 'ENGLISH'")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS scripture_progress (
                        scriptureId TEXT NOT NULL,
                        languageCode TEXT NOT NULL,
                        lastPage INTEGER NOT NULL,
                        totalPages INTEGER NOT NULL,
                        lastChapterIndex INTEGER NOT NULL,
                        lastReadAt INTEGER NOT NULL,
                        PRIMARY KEY(scriptureId, languageCode)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS scripture_bookmarks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        scriptureId TEXT NOT NULL,
                        languageCode TEXT NOT NULL,
                        pageIndex INTEGER NOT NULL,
                        chapterIndex INTEGER NOT NULL,
                        chapterTitle TEXT NOT NULL,
                        snippet TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_scripture_bookmarks_scriptureId_languageCode " +
                        "ON scripture_bookmarks(scriptureId, languageCode)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS scripture_preferences (
                        scriptureId TEXT NOT NULL,
                        isSavedInLibrary INTEGER NOT NULL,
                        isFavorite INTEGER NOT NULL,
                        preferredLanguageCode TEXT NOT NULL,
                        PRIMARY KEY(scriptureId)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE bookmarks ADD COLUMN navigationMode TEXT NOT NULL DEFAULT 'NORMAL_PAGE_SWIPE'"
                )
                db.execSQL(
                    "ALTER TABLE scripture_bookmarks ADD COLUMN navigationMode TEXT NOT NULL DEFAULT 'NORMAL_PAGE_SWIPE'"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reading_mode_progress (
                        contentType TEXT NOT NULL,
                        contentId TEXT NOT NULL,
                        languageCode TEXT NOT NULL,
                        navigationMode TEXT NOT NULL,
                        pageIndex INTEGER NOT NULL,
                        totalPages INTEGER NOT NULL,
                        chapterIndex INTEGER NOT NULL,
                        totalChapters INTEGER NOT NULL,
                        lastReadAt INTEGER NOT NULL,
                        PRIMARY KEY(contentType, contentId, languageCode, navigationMode)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reading_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sessionKey TEXT NOT NULL,
                        contentType TEXT NOT NULL,
                        contentId TEXT NOT NULL,
                        contentTitle TEXT NOT NULL,
                        languageCode TEXT NOT NULL,
                        dateKey TEXT NOT NULL,
                        startedAt INTEGER NOT NULL,
                        endedAt INTEGER NOT NULL,
                        durationSeconds INTEGER NOT NULL,
                        chaptersReadCount INTEGER NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        isActive INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_reading_sessions_sessionKey " +
                        "ON reading_sessions(sessionKey)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_reading_sessions_dateKey " +
                        "ON reading_sessions(dateKey)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_reading_sessions_contentType_contentId " +
                        "ON reading_sessions(contentType, contentId)"
                )
            }
        }

        fun getInstance(context: Context): LumoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LumoraDatabase::class.java,
                    "lumora_library.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
