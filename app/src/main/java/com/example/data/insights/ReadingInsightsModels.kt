package com.example.data.insights

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.local.BookEntity
import com.example.data.religious.ScriptureProgressEntity
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Persistent local reading session recorded strictly while the reader is foregrounded,
 * screen is unlocked, and the user is actively reading (inactivity-guarded).
 * Uses a unique `sessionKey` so periodic checkpoints upsert idempotently without double counting.
 */
@Entity(
    tableName = "reading_sessions",
    indices = [
        Index(value = ["sessionKey"], unique = true),
        Index(value = ["dateKey"]),
        Index(value = ["contentType", "contentId"]),
    ],
)
data class ReadingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionKey: String,
    val contentType: String, // "BOOK" or "SCRIPTURE"
    val contentId: String,
    val contentTitle: String,
    val languageCode: String,
    val dateKey: String, // Local calendar date YYYY-MM-DD
    val startedAt: Long,
    val endedAt: Long,
    val durationSeconds: Long,
    val chaptersReadCount: Int = 1,
    val isCompleted: Boolean = false,
    val isActive: Boolean = true,
)

data class BookStudyTimeItem(
    val contentType: String,
    val contentId: String,
    val title: String,
    val totalSeconds: Long,
    val sessionCount: Int,
    val lastReadAt: Long,
)

data class ReadingInsightsSummary(
    val lifetimeSeconds: Long = 0L,
    val todaySeconds: Long = 0L,
    val weekSeconds: Long = 0L,
    val monthSeconds: Long = 0L,
    val yearSeconds: Long = 0L,
    val totalSessions: Int = 0,
    val booksOpened: Int = 0,
    val booksCompleted: Int = 0,
    val totalChaptersRead: Int = 0,
    val longestSessionSeconds: Long = 0L,
    val dailyActivitySeconds: Map<String, Long> = emptyMap(), // "YYYY-MM-DD" -> active seconds
    val bookBreakdown: List<BookStudyTimeItem> = emptyList(),
)

/**
 * Pure, deterministic API 24+ compatible aggregation calculator for LUMORA Reading Insights.
 * Never fabricates data: every statistic derives strictly from persisted local records.
 */
object ReadingInsightsCalculator {

    fun formatDateKey(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
        return formatCalendarKey(cal)
    }

    fun formatCalendarKey(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun formatDateKey(year: Int, monthOneBased: Int, dayOfMonth: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthOneBased, dayOfMonth)
    }

    fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        if (safe == 0L) return "0m"
        if (safe < 60L) return "< 1m"
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        return if (hours > 0L) {
            "${hours}h ${minutes}m"
        } else {
            "${minutes}m"
        }
    }

    fun formatDurationDetailed(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        if (safe == 0L) return "0m"
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L && seconds > 0L -> "${minutes}m ${seconds}s"
            minutes > 0L -> "${minutes}m"
            else -> "${seconds}s"
        }
    }

    fun compute(
        sessions: List<ReadingSessionEntity>,
        books: List<BookEntity>,
        scriptureProgress: List<ScriptureProgressEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): ReadingInsightsSummary {
        val validSessions = sessions.filter { it.durationSeconds > 0L }

        val todayCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayKey = formatCalendarKey(todayCal)
        val monthPrefix = todayKey.substring(0, 7) // YYYY-MM
        val yearPrefix = todayKey.substring(0, 4) // YYYY

        // Build set of 7 dateKeys for current calendar week (Monday..Sunday)
        val weekStart = (todayCal.clone() as Calendar).apply {
            firstDayOfWeek = Calendar.MONDAY
            val dayOfWeek = get(Calendar.DAY_OF_WEEK)
            val daysFromMonday = when (dayOfWeek) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            add(Calendar.DAY_OF_MONTH, -daysFromMonday)
        }
        val weekKeys = HashSet<String>(7).apply {
            val cursor = weekStart.clone() as Calendar
            repeat(7) {
                add(formatCalendarKey(cursor))
                cursor.add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        var lifetimeSeconds = 0L
        var todaySeconds = 0L
        var weekSeconds = 0L
        var monthSeconds = 0L
        var yearSeconds = 0L
        var totalChaptersRead = 0
        var longestSessionSeconds = 0L
        val dailyMap = HashMap<String, Long>()
        val openedKeys = HashSet<Pair<String, String>>()
        val completedKeys = HashSet<Pair<String, String>>()

        val bookTitleLookup = books.associate { it.id to it.title }
        val groupedByBook = HashMap<Pair<String, String>, MutableList<ReadingSessionEntity>>()

        for (s in validSessions) {
            val dur = s.durationSeconds.coerceAtLeast(0L)
            lifetimeSeconds += dur
            if (s.dateKey == todayKey) todaySeconds += dur
            if (s.dateKey in weekKeys) weekSeconds += dur
            if (s.dateKey.startsWith(monthPrefix)) monthSeconds += dur
            if (s.dateKey.startsWith(yearPrefix)) yearSeconds += dur
            if (dur > longestSessionSeconds) longestSessionSeconds = dur
            totalChaptersRead += s.chaptersReadCount.coerceAtLeast(0)

            dailyMap[s.dateKey] = (dailyMap[s.dateKey] ?: 0L) + dur

            val key = s.contentType to s.contentId
            openedKeys.add(key)
            if (s.isCompleted) completedKeys.add(key)
            groupedByBook.getOrPut(key) { mutableListOf() }.add(s)
        }

        // Also include books/scriptures already opened or completed prior to session tracking
        for (book in books) {
            if (book.latestReadAt > 0L) {
                val key = "BOOK" to book.id
                openedKeys.add(key)
                val enDone = book.hasCompleteContent && book.lastReadAt > 0L &&
                    book.totalPages > 0 && book.lastReadPage >= book.totalPages - 1
                val hiDone = book.hasCompleteHinglish && book.lastReadAtHinglish > 0L &&
                    book.hinglishTotalPages > 0 && book.lastReadPageHinglish >= book.hinglishTotalPages - 1
                if (enDone || hiDone) {
                    completedKeys.add(key)
                }
            }
        }
        for (sp in scriptureProgress) {
            if (sp.lastReadAt > 0L) {
                val key = "SCRIPTURE" to sp.scriptureId
                openedKeys.add(key)
                if (sp.totalPages > 0 && sp.lastPage >= sp.totalPages - 1) {
                    completedKeys.add(key)
                }
            }
        }

        val breakdown = groupedByBook.entries.map { (key, list) ->
            val (type, id) = key
            val latest = list.maxByOrNull { it.endedAt }
            val resolvedTitle = when {
                type == "BOOK" -> bookTitleLookup[id]?.takeIf { it.isNotBlank() }
                    ?: latest?.contentTitle.orEmpty()
                else -> latest?.contentTitle.orEmpty()
            }.ifBlank { id }
            BookStudyTimeItem(
                contentType = type,
                contentId = id,
                title = resolvedTitle,
                totalSeconds = list.sumOf { it.durationSeconds.coerceAtLeast(0L) },
                sessionCount = list.size,
                lastReadAt = latest?.endedAt ?: 0L,
            )
        }.sortedByDescending { it.totalSeconds }

        return ReadingInsightsSummary(
            lifetimeSeconds = lifetimeSeconds,
            todaySeconds = todaySeconds,
            weekSeconds = weekSeconds,
            monthSeconds = monthSeconds,
            yearSeconds = yearSeconds,
            totalSessions = validSessions.size,
            booksOpened = openedKeys.size,
            booksCompleted = completedKeys.size,
            totalChaptersRead = totalChaptersRead,
            longestSessionSeconds = longestSessionSeconds,
            dailyActivitySeconds = dailyMap,
            bookBreakdown = breakdown,
        )
    }
}
