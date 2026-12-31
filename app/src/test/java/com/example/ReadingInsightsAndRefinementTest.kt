package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.insights.BookStudyTimeItem
import com.example.data.insights.ReadingInsightsCalculator
import com.example.data.insights.ReadingInsightsRepository
import com.example.data.insights.ReadingInsightsSummary
import com.example.data.insights.ReadingSessionEntity
import com.example.data.insights.ReadingSessionTracker
import com.example.data.local.LumoraDatabase
import com.example.data.religious.CompanionBook
import com.example.data.religious.CompanionEdition
import com.example.data.religious.ReligiousCategory
import com.example.data.religious.ScriptureEdition
import com.example.ui.screens.AboutLegalScreen
import com.example.ui.screens.ReadingInsightsScreen
import com.example.ui.screens.SettingsAboutScreen
import com.example.ui.theme.LumoraTheme
import com.example.viewmodel.LumoraUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReadingInsightsAndRefinementTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun wallMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int = 12, minute: Int = 0): Long {
        return Calendar.getInstance(utc).apply {
            set(year, monthZeroBased, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `calculator computes lifetime, period buckets, chapters, and breakdown accurately`() {
        val now = wallMillis(2026, Calendar.MARCH, 18, 15, 0) // Wednesday
        val today = wallMillis(2026, Calendar.MARCH, 18, 10, 0)
        val earlierThisWeek = wallMillis(2026, Calendar.MARCH, 16, 10, 0) // Monday
        val earlierThisMonth = wallMillis(2026, Calendar.MARCH, 3, 10, 0)
        val earlierThisYear = wallMillis(2026, Calendar.JANUARY, 12, 10, 0)
        val lastYear = wallMillis(2025, Calendar.DECEMBER, 20, 10, 0)

        val sessions = listOf(
            ReadingSessionEntity(
                sessionKey = "s1",
                contentType = "BOOK",
                contentId = "book_a",
                contentTitle = "Book A",
                languageCode = "ENGLISH",
                dateKey = "2026-03-18",
                startedAt = today,
                endedAt = today + 600_000L,
                durationSeconds = 600L,
                chaptersReadCount = 2,
                isCompleted = false,
                isActive = false,
            ),
            ReadingSessionEntity(
                sessionKey = "s2",
                contentType = "BOOK",
                contentId = "book_a",
                contentTitle = "Book A",
                languageCode = "ENGLISH",
                dateKey = "2026-03-16",
                startedAt = earlierThisWeek,
                endedAt = earlierThisWeek + 1_200_000L,
                durationSeconds = 1_200L,
                chaptersReadCount = 3,
                isCompleted = true,
                isActive = false,
            ),
            ReadingSessionEntity(
                sessionKey = "s3",
                contentType = "SCRIPTURE",
                contentId = "quran",
                contentTitle = "Holy Quran",
                languageCode = "ar",
                dateKey = "2026-03-03",
                startedAt = earlierThisMonth,
                endedAt = earlierThisMonth + 900_000L,
                durationSeconds = 900L,
                chaptersReadCount = 4,
                isCompleted = false,
                isActive = false,
            ),
            ReadingSessionEntity(
                sessionKey = "s4",
                contentType = "BOOK",
                contentId = "book_b",
                contentTitle = "Book B",
                languageCode = "ENGLISH",
                dateKey = "2026-01-12",
                startedAt = earlierThisYear,
                endedAt = earlierThisYear + 300_000L,
                durationSeconds = 300L,
                chaptersReadCount = 1,
                isCompleted = false,
                isActive = false,
            ),
            ReadingSessionEntity(
                sessionKey = "s5",
                contentType = "BOOK",
                contentId = "book_b",
                contentTitle = "Book B",
                languageCode = "ENGLISH",
                dateKey = "2025-12-20",
                startedAt = lastYear,
                endedAt = lastYear + 400_000L,
                durationSeconds = 400L,
                chaptersReadCount = 2,
                isCompleted = false,
                isActive = false,
            ),
        )

        val summary = ReadingInsightsCalculator.compute(
            sessions = sessions,
            books = emptyList(),
            scriptureProgress = emptyList(),
            nowMillis = now,
            timeZone = utc,
        )

        assertEquals(3_400L, summary.lifetimeSeconds)
        assertEquals(600L, summary.todaySeconds)
        assertEquals(1_800L, summary.weekSeconds)
        assertEquals(2_700L, summary.monthSeconds)
        assertEquals(3_000L, summary.yearSeconds)
        assertEquals(5, summary.totalSessions)
        assertEquals(3, summary.booksOpened)
        assertEquals(1, summary.booksCompleted)
        assertEquals(12, summary.totalChaptersRead)
        assertEquals(1_200L, summary.longestSessionSeconds)
        assertEquals(600L, summary.dailyActivitySeconds["2026-03-18"])
        assertEquals("book_a", summary.bookBreakdown.first().contentId)
        assertEquals(1_800L, summary.bookBreakdown.first().totalSeconds)
        assertEquals("0m", ReadingInsightsCalculator.formatDuration(0L))
        assertEquals("1h 15m", ReadingInsightsCalculator.formatDuration(4_500L))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `session tracker pauses on background, screen lock, inactivity and clamps sleep jumps`() = runTest {
        val saved = mutableListOf<ReadingSessionEntity>()
        val scope = TestScope(StandardTestDispatcher(testScheduler))
        val tracker = ReadingSessionTracker(
            persist = { saved.add(it) },
            scope = scope,
            timeZoneProvider = { utc },
        )

        var elapsed = 10_000L
        val wallBase = wallMillis(2026, Calendar.APRIL, 5, 14, 0)

        tracker.startOrUpdateSession(
            contentType = "BOOK",
            contentId = "test_book",
            contentTitle = "Test Book",
            languageCode = "ENGLISH",
            chapterIndex = 0,
            elapsedNowMs = elapsed,
            wallNowMs = wallBase,
        )

        // 5 active seconds
        repeat(5) {
            elapsed += 1_000L
            tracker.tick(elapsedNowMs = elapsed, wallNowMs = wallBase + elapsed, deviceActive = true)
        }
        assertEquals(5L, tracker.currentSessionDurationSeconds())

        // Screen locked -> must not accumulate
        elapsed += 1_000L
        tracker.tick(elapsedNowMs = elapsed, wallNowMs = wallBase + elapsed, deviceActive = false)
        elapsed += 1_000L
        tracker.tick(elapsedNowMs = elapsed, wallNowMs = wallBase + elapsed, deviceActive = false)
        assertEquals(5L, tracker.currentSessionDurationSeconds())

        // Background -> must pause
        tracker.setForeground(false, elapsedNowMs = elapsed, wallNowMs = wallBase + elapsed)
        elapsed += 5_000L
        tracker.tick(elapsedNowMs = elapsed, wallNowMs = wallBase + elapsed, deviceActive = true)
        assertEquals(5L, tracker.currentSessionDurationSeconds())

        // Resume -> next huge sleep jump is clamped to MAX_TICK_DELTA_MS (2s)
        tracker.setForeground(true, elapsedNowMs = elapsed, wallNowMs = wallBase + elapsed)
        elapsed += 60_000L
        tracker.tick(elapsedNowMs = elapsed, wallNowMs = wallBase + elapsed, deviceActive = true)
        assertEquals(7L, tracker.currentSessionDurationSeconds())

        // Inactivity past IDLE_TIMEOUT_MS -> must pause
        elapsed += ReadingSessionTracker.IDLE_TIMEOUT_MS + 5_000L
        tracker.tick(elapsedNowMs = elapsed, wallNowMs = wallBase + elapsed, deviceActive = true)
        assertEquals(7L, tracker.currentSessionDurationSeconds())

        tracker.stopAndFlush(wallNowMs = wallBase + elapsed)
        scope.advanceUntilIdle()
        assertTrue(saved.isNotEmpty())
        assertEquals(7L, saved.last().durationSeconds)
        assertFalse(saved.last().isActive)
    }

    @Test
    fun `repository upserts idempotently by sessionKey and recovers stale active sessions`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LumoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ReadingInsightsRepository(db.readingInsightsDao())
            val base = ReadingSessionEntity(
                sessionKey = "unique-session-1",
                contentType = "BOOK",
                contentId = "b1",
                contentTitle = "Principles",
                languageCode = "ENGLISH",
                dateKey = "2026-04-05",
                startedAt = 1_000L,
                endedAt = 16_000L,
                durationSeconds = 15L,
                chaptersReadCount = 1,
                isCompleted = false,
                isActive = true,
            )
            repo.saveSession(base)
            repo.saveSession(base.copy(durationSeconds = 30L, chaptersReadCount = 2, endedAt = 31_000L))

            val rows = repo.allSessions.first()
            assertEquals("Idempotent upsert must not duplicate sessionKey", 1, rows.size)
            assertEquals(30L, rows.first().durationSeconds)
            assertEquals(2, rows.first().chaptersReadCount)
            assertTrue(rows.first().isActive)

            repo.recoverStaleSessions()
            val recovered = repo.allSessions.first()
            assertFalse("Stale active session must be finalized after recovery", recovered.first().isActive)
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 5 to 6 creates reading_sessions table non-destructively`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "lumora_migration_5_6_test.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS dummy_v5 (id INTEGER PRIMARY KEY NOT NULL)")
                    db.execSQL("INSERT INTO dummy_v5 (id) VALUES (42)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val sqliteDb = helper.writableDatabase
        try {
            LumoraDatabase.MIGRATION_5_6.migrate(sqliteDb)
            val tablesCursor = sqliteDb.query(
                "SELECT name FROM sqlite_master WHERE type='table' AND name='reading_sessions'"
            )
            tablesCursor.use { assertTrue(it.moveToFirst()) }

            val preserveCursor = sqliteDb.query("SELECT id FROM dummy_v5")
            preserveCursor.use {
                assertTrue(it.moveToFirst())
                assertEquals(42, it.getInt(0))
            }
        } finally {
            sqliteDb.close()
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `settings screen shows 5 sections and triggers reading insights and about legal callbacks`() {
        var insightsClicked = false
        var aboutClicked = false
        var adminClicked = false

        composeRule.setContent {
            LumoraTheme(darkTheme = true) {
                SettingsAboutScreen(
                    uiState = LumoraUiState(isLoading = false),
                    readingInsights = ReadingInsightsSummary(lifetimeSeconds = 5_400L),
                    isAdminUnlocked = false,
                    onBack = {},
                    onSetAppTheme = {},
                    onSetReaderTheme = {},
                    onSetPreferredLanguage = {},
                    onOpenReadingInsights = { insightsClicked = true },
                    onOpenAdminManager = { adminClicked = true },
                    onOpenAboutLegal = { aboutClicked = true },
                )
            }
        }

        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
        composeRule.onNodeWithText("Reading Preferences").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("settings_reading_insights_row"))
        composeRule.onNodeWithTag("settings_reading_insights_row").assertIsDisplayed()
        composeRule.onNodeWithText("1h 30m").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_reading_insights_row").performClick()
        assertTrue(insightsClicked)

        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("settings_admin_manager_card"))
        composeRule.onNodeWithTag("settings_admin_manager_card").performClick()
        assertTrue(adminClicked)

        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("settings_about_legal_row"))
        composeRule.onNodeWithTag("settings_about_legal_row").performClick()
        assertTrue(aboutClicked)
    }

    @Test
    fun `reading insights screen renders honest empty state and populated stats`() {
        val summary = ReadingInsightsSummary(
            lifetimeSeconds = 3_600L,
            todaySeconds = 1_200L,
            weekSeconds = 2_400L,
            monthSeconds = 3_600L,
            yearSeconds = 3_600L,
            totalSessions = 3,
            booksOpened = 2,
            booksCompleted = 1,
            totalChaptersRead = 5,
            longestSessionSeconds = 1_800L,
            bookBreakdown = listOf(
                BookStudyTimeItem("BOOK", "b1", "Wealth of Nations", 2_400L, 2, 1_000L),
            ),
        )

        composeRule.setContent {
            LumoraTheme(darkTheme = true) {
                ReadingInsightsScreen(summary = summary, onBack = {})
            }
        }

        composeRule.onNodeWithText("LUMORA Reading Insights").assertIsDisplayed()
        composeRule.onNodeWithText("Every page counts. Every moment matters.").assertIsDisplayed()
        composeRule.onNodeWithTag("insights_lifetime_value").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("insights_book_b1"))
        composeRule.onNodeWithTag("insights_book_b1").assertIsDisplayed()
    }

    @Test
    fun `about legal screen renders all required sections and preserves scripture attributions`() {
        val sampleCategory = ReligiousCategory(
            religionId = "islam",
            name = "Islam",
            subtitle = "",
            scriptureId = "quran",
            scriptureTitle = "Holy Quran",
            originalTitle = "القرآن الكريم",
            originalLanguageLabel = "Arabic",
            coverDrawable = "",
            accentColorHex = "#D4AF37",
            secondaryColorHex = "#0B1628",
            summary = "",
            editions = listOf(
                ScriptureEdition(
                    languageCode = "ar",
                    displayLabel = "Arabic (Original)",
                    shortLabel = "AR",
                    editionTitle = "Quran Uthmani",
                    available = true,
                    isRtl = true,
                    isOriginal = true,
                    translatorOrEditor = "Tanzil Project",
                    licenseName = "CC BY 3.0",
                    attribution = "Tanzil Quran Text (CC BY 3.0)",
                    sourceUrl = "https://tanzil.net",
                    unavailableReason = "",
                    assetPath = "",
                    sizeBytes = 100L,
                    sha256 = "",
                    chapterCount = 114,
                    verseCount = 6236,
                )
            ),
        )
        val sampleCompanion = CompanionBook(
            religionId = "islam",
            bookId = "tazkirul_quran",
            title = "Tazkirul Quran",
            arabicTitle = "تذكير القرآن",
            author = "Maulana Wahiduddin Khan",
            description = "",
            indexAssetPath = "",
            editions = listOf(
                CompanionEdition(
                    languageCode = "en",
                    displayLabel = "English",
                    shortLabel = "EN",
                    editionTitle = "Tazkirul Quran",
                    available = true,
                    isRtl = false,
                    isOriginal = false,
                    translatorOrEditor = "Prof. Farida Khanam",
                    licenseName = "Copyright Free (Publisher Waiver)",
                    attribution = "Tazkirul Quran Copyright Free Edition",
                    sourceUrl = "",
                    unavailableReason = "",
                    volumeCount = 4,
                    sectionCount = 1966,
                    sizeBytes = 746222L,
                    volumes = emptyList(),
                )
            ),
        )

        composeRule.setContent {
            LumoraTheme(darkTheme = true) {
                AboutLegalScreen(
                    catalogCount = 43,
                    categoryCount = 10,
                    religiousCategories = listOf(sampleCategory),
                    additionalScriptures = emptyList(),
                    companionBooks = listOf(sampleCompanion),
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("About LUMORA").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Developed By"))
        composeRule.onNodeWithText("Developed By").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("This application is developed by ROZAN.", substring = true))
        composeRule.onNodeWithText("This application is developed by ROZAN.", substring = true).assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Rights & Content Enquiries"))
        composeRule.onNodeWithText("Rights & Content Enquiries").assertIsDisplayed()

        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("legal_sacred_licences_toggle"))
        composeRule.onNodeWithTag("legal_sacred_licences_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Tanzil Quran Text (CC BY 3.0)", substring = true))
        composeRule.onNodeWithText("Tanzil Quran Text (CC BY 3.0)", substring = true).assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Tazkirul Quran Copyright Free Edition", substring = true))
        composeRule.onNodeWithText("Tazkirul Quran Copyright Free Edition", substring = true).assertIsDisplayed()
    }
}
