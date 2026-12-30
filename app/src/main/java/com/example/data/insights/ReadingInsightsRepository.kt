package com.example.data.insights

import kotlinx.coroutines.flow.Flow

class ReadingInsightsRepository(
    private val dao: ReadingInsightsDao,
) {
    val allSessions: Flow<List<ReadingSessionEntity>> = dao.observeAllSessions()

    suspend fun saveSession(session: ReadingSessionEntity) {
        if (session.durationSeconds <= 0L) return
        val existing = dao.getSessionByKey(session.sessionKey)
        val row = if (existing != null) {
            session.copy(id = existing.id)
        } else {
            session
        }
        dao.upsertSession(row)
    }

    suspend fun recoverStaleSessions() {
        dao.finalizeStaleActiveSessions()
    }
}
