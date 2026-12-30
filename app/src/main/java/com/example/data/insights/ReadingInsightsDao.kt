package com.example.data.insights

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingInsightsDao {

    @Query("SELECT * FROM reading_sessions ORDER BY endedAt DESC")
    fun observeAllSessions(): Flow<List<ReadingSessionEntity>>

    @Query("SELECT * FROM reading_sessions WHERE sessionKey = :sessionKey LIMIT 1")
    suspend fun getSessionByKey(sessionKey: String): ReadingSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: ReadingSessionEntity): Long

    @Query("UPDATE reading_sessions SET isActive = 0 WHERE isActive = 1")
    suspend fun finalizeStaleActiveSessions()
}
