package com.example.data.insights

import android.app.KeyguardManager
import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.TimeZone
import java.util.UUID

/**
 * Lifecycle-aware, monotonic-clock reading session tracker.
 *
 * Guarantees:
 * - Only one session is tracked at a time (no duplicate counting).
 * - Counts elapsed time strictly using a monotonic clock clamped per tick (`<= MAX_TICK_DELTA_MS`),
 *   so wall-clock changes or sleep/wake jumps never inflate study time.
 * - Counts ONLY while the reader is foregrounded, device screen is interactive & unlocked,
 *   and the user has not been inactive for >= [IDLE_TIMEOUT_MS].
 * - Checkpoints every [CHECKPOINT_INTERVAL_MS] using idempotent `sessionKey` upserts.
 * - Splits cleanly across local midnight boundaries so daily/weekly/calendar buckets remain accurate.
 */
class ReadingSessionTracker(
    private val persist: suspend (ReadingSessionEntity) -> Unit,
    private val scope: CoroutineScope,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() },
) {
    private data class ActiveSession(
        val sessionKey: String,
        val contentType: String,
        val contentId: String,
        val contentTitle: String,
        val languageCode: String,
        val dateKey: String,
        val startedAtWallMs: Long,
        var lastEndedAtWallMs: Long,
        var accumulatedMs: Long,
        var lastSavedSeconds: Long,
        var lastCheckpointElapsedMs: Long,
        val visitedChapters: MutableSet<Int>,
        var isCompleted: Boolean,
        var isActive: Boolean,
    ) {
        fun toEntity(): ReadingSessionEntity = ReadingSessionEntity(
            sessionKey = sessionKey,
            contentType = contentType,
            contentId = contentId,
            contentTitle = contentTitle,
            languageCode = languageCode,
            dateKey = dateKey,
            startedAt = startedAtWallMs,
            endedAt = lastEndedAtWallMs,
            durationSeconds = (accumulatedMs / 1000L).coerceAtLeast(0L),
            chaptersReadCount = visitedChapters.size.coerceAtLeast(1),
            isCompleted = isCompleted,
            isActive = isActive,
        )
    }

    private var active: ActiveSession? = null
    private var isForeground: Boolean = true
    private var lastTickElapsedMs: Long? = null
    private var lastInteractionElapsedMs: Long = 0L

    @Synchronized
    fun startOrUpdateSession(
        contentType: String,
        contentId: String,
        contentTitle: String,
        languageCode: String,
        chapterIndex: Int = 0,
        isCompleted: Boolean = false,
        elapsedNowMs: Long = SystemClock.elapsedRealtime(),
        wallNowMs: Long = System.currentTimeMillis(),
    ) {
        val current = active
        if (current != null &&
            current.contentType == contentType &&
            current.contentId == contentId &&
            current.languageCode == languageCode
        ) {
            current.visitedChapters.add(chapterIndex.coerceAtLeast(0))
            if (isCompleted) current.isCompleted = true
            lastInteractionElapsedMs = elapsedNowMs
            return
        }

        // Different book/edition — finalize previous session immediately before starting the new one.
        if (current != null) {
            finalizeLocked(current, wallNowMs)
        }

        val safeChapter = chapterIndex.coerceAtLeast(0)
        val dateKey = ReadingInsightsCalculator.formatDateKey(wallNowMs, timeZoneProvider())
        active = ActiveSession(
            sessionKey = UUID.randomUUID().toString(),
            contentType = contentType,
            contentId = contentId,
            contentTitle = contentTitle,
            languageCode = languageCode,
            dateKey = dateKey,
            startedAtWallMs = wallNowMs,
            lastEndedAtWallMs = wallNowMs,
            accumulatedMs = 0L,
            lastSavedSeconds = 0L,
            lastCheckpointElapsedMs = elapsedNowMs,
            visitedChapters = mutableSetOf(safeChapter),
            isCompleted = isCompleted,
            isActive = true,
        )
        lastTickElapsedMs = elapsedNowMs
        lastInteractionElapsedMs = elapsedNowMs
    }

    @Synchronized
    fun recordUserInteraction(elapsedNowMs: Long = SystemClock.elapsedRealtime()) {
        lastInteractionElapsedMs = elapsedNowMs
    }

    @Synchronized
    fun onChapterVisited(
        chapterIndex: Int,
        isCompleted: Boolean = false,
        elapsedNowMs: Long = SystemClock.elapsedRealtime(),
    ) {
        val current = active ?: return
        current.visitedChapters.add(chapterIndex.coerceAtLeast(0))
        if (isCompleted) current.isCompleted = true
        lastInteractionElapsedMs = elapsedNowMs
    }

    @Synchronized
    fun setForeground(
        foreground: Boolean,
        elapsedNowMs: Long = SystemClock.elapsedRealtime(),
        wallNowMs: Long = System.currentTimeMillis(),
    ) {
        if (isForeground == foreground) return
        isForeground = foreground
        if (!foreground) {
            // Pause immediately and checkpoint whatever active time was accumulated so far.
            lastTickElapsedMs = null
            active?.let { checkpointLocked(it, elapsedNowMs, wallNowMs, force = true) }
        } else {
            // Reset tick anchor and interaction anchor cleanly when returning to the reader.
            lastTickElapsedMs = elapsedNowMs
            lastInteractionElapsedMs = elapsedNowMs
        }
    }

    /**
     * Advances the active session timer by the clamped monotonic delta since the last tick.
     * Safe to call every second from UI loop or deterministically from unit tests.
     */
    @Synchronized
    fun tick(
        elapsedNowMs: Long = SystemClock.elapsedRealtime(),
        wallNowMs: Long = System.currentTimeMillis(),
        deviceActive: Boolean = true,
    ) {
        val current = active ?: return
        if (!isForeground || !deviceActive) {
            lastTickElapsedMs = null
            return
        }

        // Check local midnight rollover so daily buckets stay accurate across overnight reading.
        val todayKey = ReadingInsightsCalculator.formatDateKey(wallNowMs, timeZoneProvider())
        if (todayKey != current.dateKey) {
            val prev = current
            finalizeLocked(prev, wallNowMs)
            active = ActiveSession(
                sessionKey = UUID.randomUUID().toString(),
                contentType = prev.contentType,
                contentId = prev.contentId,
                contentTitle = prev.contentTitle,
                languageCode = prev.languageCode,
                dateKey = todayKey,
                startedAtWallMs = wallNowMs,
                lastEndedAtWallMs = wallNowMs,
                accumulatedMs = 0L,
                lastSavedSeconds = 0L,
                lastCheckpointElapsedMs = elapsedNowMs,
                visitedChapters = prev.visitedChapters.toMutableSet(),
                isCompleted = prev.isCompleted,
                isActive = true,
            )
            lastTickElapsedMs = elapsedNowMs
            return
        }

        val idleMs = elapsedNowMs - lastInteractionElapsedMs
        if (idleMs >= IDLE_TIMEOUT_MS) {
            lastTickElapsedMs = null
            checkpointLocked(current, elapsedNowMs, wallNowMs, force = false)
            return
        }

        val prevTick = lastTickElapsedMs
        if (prevTick != null && elapsedNowMs > prevTick) {
            val clampedDelta = (elapsedNowMs - prevTick).coerceAtMost(MAX_TICK_DELTA_MS)
            current.accumulatedMs += clampedDelta
            current.lastEndedAtWallMs = wallNowMs
        }
        lastTickElapsedMs = elapsedNowMs

        if (elapsedNowMs - current.lastCheckpointElapsedMs >= CHECKPOINT_INTERVAL_MS) {
            checkpointLocked(current, elapsedNowMs, wallNowMs, force = false)
        }
    }

    @Synchronized
    fun stopAndFlush(
        wallNowMs: Long = System.currentTimeMillis(),
    ) {
        val current = active ?: return
        active = null
        lastTickElapsedMs = null
        finalizeLocked(current, wallNowMs)
    }

    @Synchronized
    fun currentSessionDurationSeconds(): Long {
        return (active?.accumulatedMs ?: 0L) / 1000L
    }

    @Synchronized
    fun currentSessionKey(): String? = active?.sessionKey

    private fun checkpointLocked(
        session: ActiveSession,
        elapsedNowMs: Long,
        wallNowMs: Long,
        force: Boolean,
    ) {
        val seconds = session.accumulatedMs / 1000L
        if (seconds < MIN_RECORDABLE_SECONDS) return
        if (!force && seconds == session.lastSavedSeconds) return
        session.lastEndedAtWallMs = maxOf(session.lastEndedAtWallMs, wallNowMs)
        session.lastSavedSeconds = seconds
        session.lastCheckpointElapsedMs = elapsedNowMs
        val snapshot = session.toEntity()
        scope.launch { persist(snapshot) }
    }

    private fun finalizeLocked(
        session: ActiveSession,
        wallNowMs: Long,
    ) {
        session.isActive = false
        val seconds = session.accumulatedMs / 1000L
        if (seconds < MIN_RECORDABLE_SECONDS) return
        session.lastEndedAtWallMs = maxOf(session.lastEndedAtWallMs, wallNowMs)
        session.lastSavedSeconds = seconds
        val snapshot = session.toEntity()
        scope.launch { persist(snapshot) }
    }

    companion object {
        const val IDLE_TIMEOUT_MS: Long = 180_000L // 3 minutes without interaction
        const val CHECKPOINT_INTERVAL_MS: Long = 15_000L // Persist every 15s
        const val MAX_TICK_DELTA_MS: Long = 2_000L // Clamp sleep/wake or debugger spikes
        const val MIN_RECORDABLE_SECONDS: Long = 1L

        fun isDeviceInteractiveAndUnlocked(context: Context): Boolean {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val interactive = powerManager?.isInteractive ?: true
            val locked = keyguardManager?.isKeyguardLocked ?: false
            return interactive && !locked
        }
    }
}
