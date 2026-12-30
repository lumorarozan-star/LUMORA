package com.example.data.religious

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReligiousDao {
    @Query("SELECT * FROM scripture_progress ORDER BY lastReadAt DESC")
    fun observeAllProgress(): Flow<List<ScriptureProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: ScriptureProgressEntity)

    @Query("SELECT * FROM scripture_bookmarks ORDER BY createdAt DESC")
    fun observeAllBookmarks(): Flow<List<ScriptureBookmarkEntity>>

    @Query(
        "SELECT * FROM scripture_bookmarks " +
            "WHERE scriptureId = :scriptureId AND languageCode = :languageCode " +
            "ORDER BY pageIndex ASC"
    )
    fun observeBookmarksForEdition(
        scriptureId: String,
        languageCode: String,
    ): Flow<List<ScriptureBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: ScriptureBookmarkEntity): Long

    @Query(
        "DELETE FROM scripture_bookmarks " +
            "WHERE scriptureId = :scriptureId AND languageCode = :languageCode AND pageIndex = :pageIndex"
    )
    suspend fun deleteBookmarkAtPage(
        scriptureId: String,
        languageCode: String,
        pageIndex: Int,
    )

    @Query(
        "DELETE FROM scripture_bookmarks " +
            "WHERE scriptureId = :scriptureId AND languageCode = :languageCode " +
            "AND pageIndex = :pageIndex AND navigationMode = :navigationMode"
    )
    suspend fun deleteBookmarkAtPageForMode(
        scriptureId: String,
        languageCode: String,
        pageIndex: Int,
        navigationMode: String,
    )

    @Query("DELETE FROM scripture_bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: Long)

    @Query("SELECT * FROM reading_mode_progress WHERE contentType = 'SCRIPTURE' ORDER BY lastReadAt DESC")
    fun observeAllModeProgress(): Flow<List<com.example.data.local.ReadingModeProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModeProgress(progress: com.example.data.local.ReadingModeProgressEntity)

    @Query("SELECT * FROM scripture_preferences")
    fun observeAllPreferences(): Flow<List<ScripturePreferenceEntity>>

    @Query("SELECT * FROM scripture_preferences WHERE scriptureId = :scriptureId LIMIT 1")
    suspend fun getPreference(scriptureId: String): ScripturePreferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreference(pref: ScripturePreferenceEntity)
}
