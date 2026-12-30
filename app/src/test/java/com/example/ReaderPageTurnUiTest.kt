package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ContentSourceType
import com.example.data.local.ReaderThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.reader.LoadedBookContent
import com.example.data.reader.ReaderChapter
import com.example.data.reader.ReaderPage
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.theme.LumoraTheme
import com.example.viewmodel.LumoraUiState
import com.example.viewmodel.ReaderContentState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class ReaderPageTurnUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleCategory = CategoryEntity(
        id = "history",
        name = "History",
        shortDescription = "Historical works",
        iconKey = "history",
        targetBookCount = 5,
        colorHex = 0xFF4A2E20,
        displayOrder = 1
    )

    private val sampleBook = BookEntity(
        id = "sample_book",
        categoryId = "history",
        title = "The Histories",
        author = "Herodotus",
        description = "Ancient historical narrative.",
        subject = "History",
        keywords = "history",
        publicationYear = "440 BCE",
        edition = "Public Domain",
        sourceName = "Project Gutenberg",
        sourceUrl = "",
        licenseName = "Public Domain (US)",
        licenseSummary = "Public domain.",
        copyrightStatus = "Public Domain",
        allowOnlineRead = true,
        allowPdfAccess = false,
        allowDownload = false,
        allowRedistribution = true,
        allowCommercialUse = true,
        reviewNote = "",
        isFeatured = true,
        isPopular = true,
        totalPages = 5,
        contentSourceType = ContentSourceType.BUNDLED_ASSET.name,
        hasCompleteContent = true,
        isDownloadedOffline = true,
    )

    private val sampleLoadedContent = LoadedBookContent(
        title = "The Histories",
        sourceBadge = "Classic Edition",
        isCompleteBook = true,
        chapters = listOf(
            ReaderChapter(0, "Book I — Clio", 0),
            ReaderChapter(1, "Book II — Euterpe", 2)
        ),
        pages = List(5) { idx ->
            ReaderPage(
                chapterTitle = if (idx < 2) "Book I — Clio" else "Book II — Euterpe",
                text = "Opening paragraph on page ${idx + 1} with classic readable prose.\n\nSecond paragraph continuing the narrative gracefully on warm ivory paper."
            )
        }
    )

    @Test
    fun `reader starts distraction-free, toggles controls on center tap, and auto-hides`() {
        val uiState = LumoraUiState(
            categories = listOf(sampleCategory),
            allBooks = listOf(sampleBook),
            preferences = UserPreferences(readerThemeMode = ReaderThemeMode.LIGHT, readerUseSerif = true),
            isLoading = false,
        )

        composeRule.setContent {
            LumoraTheme(darkTheme = false) {
                ReaderScreen(
                    bookId = sampleBook.id,
                    initialPage = 0,
                    initialLanguage = com.example.data.local.BookLanguage.ENGLISH,
                    isAdminPreview = false,
                    uiState = uiState,
                    readerState = ReaderContentState.Ready(sampleLoadedContent),
                    onLoadBook = { _, _ -> },
                    onBack = {},
                    onSaveProgress = { _, _, _, _, _ -> },
                    onToggleBookmark = { _, _, _, _, _, _ -> },
                    onSetReaderTheme = {},
                    onSetFontSize = {},
                    onSetUseSerif = {},
                    onSetFullScreen = {},
                )
            }
        }
        composeRule.waitForIdle()

        // Distraction-free by default: top & bottom bars are hidden
        assertTrue(
            "Top bar should be hidden by default",
            composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("reader_top_bar")).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Bottom bar should be hidden by default",
            composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("reader_bottom_bar")).fetchSemanticsNodes().isEmpty()
        )

        // Tap center of page to reveal controls
        composeRule.onNodeWithTag("reader_tap_surface").performTouchInput { click(center) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("reader_bottom_bar").assertIsDisplayed()

        // Auto-hide after inactivity (~4.5s)
        composeRule.mainClock.advanceTimeBy(5200L)
        composeRule.waitForIdle()
        assertTrue(
            "Top bar should auto-hide after inactivity",
            composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("reader_top_bar")).fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun `reader supports swipe left to next page and swipe right back to previous page`() {
        val savedPages = mutableListOf<Int>()
        val uiState = LumoraUiState(
            categories = listOf(sampleCategory),
            allBooks = listOf(sampleBook),
            preferences = UserPreferences(readerThemeMode = ReaderThemeMode.LIGHT, readerUseSerif = true),
            isLoading = false,
        )

        composeRule.setContent {
            LumoraTheme(darkTheme = false) {
                ReaderScreen(
                    bookId = sampleBook.id,
                    initialPage = 0,
                    initialLanguage = com.example.data.local.BookLanguage.ENGLISH,
                    isAdminPreview = false,
                    uiState = uiState,
                    readerState = ReaderContentState.Ready(sampleLoadedContent),
                    onLoadBook = { _, _ -> },
                    onBack = {},
                    onSaveProgress = { _, page, _, _, _ -> savedPages.add(page) },
                    onToggleBookmark = { _, _, _, _, _, _ -> },
                    onSetReaderTheme = {},
                    onSetFontSize = {},
                    onSetUseSerif = {},
                    onSetFullScreen = {},
                )
            }
        }
        composeRule.waitForIdle()

        // Reveal controls to inspect indicator
        composeRule.onNodeWithTag("reader_tap_surface").performTouchInput { click(center) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 of 5").assertIsDisplayed()

        // Swipe right-to-left (next page)
        composeRule.onNodeWithTag("reader_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 of 5").assertIsDisplayed()

        // Swipe left-to-right (previous page)
        composeRule.onNodeWithTag("reader_pager").performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 of 5").assertIsDisplayed()

        assertTrue("Expected reading progress to record page 1 (second page)", savedPages.contains(1))
    }

    @Test
    fun `reader controls support prev next bookmark light dark toggle and language switch`() {
        var bookmarkedPage = -1
        var bookmarkedLang: com.example.data.local.BookLanguage? = null
        var toggledTheme: ReaderThemeMode? = null
        var switchedLang: com.example.data.local.BookLanguage? = null
        val uiState = LumoraUiState(
            categories = listOf(sampleCategory),
            allBooks = listOf(sampleBook),
            preferences = UserPreferences(readerThemeMode = ReaderThemeMode.LIGHT),
            isLoading = false,
        )

        composeRule.setContent {
            LumoraTheme(darkTheme = false) {
                ReaderScreen(
                    bookId = sampleBook.id,
                    initialPage = 0,
                    initialLanguage = com.example.data.local.BookLanguage.ENGLISH,
                    isAdminPreview = false,
                    uiState = uiState,
                    readerState = ReaderContentState.Ready(sampleLoadedContent),
                    onLoadBook = { _, _ -> },
                    onBack = {},
                    onSaveProgress = { _, _, _, _, _ -> },
                    onToggleBookmark = { _, page, _, _, _, lang ->
                        bookmarkedPage = page
                        bookmarkedLang = lang
                    },
                    onSetBookLanguage = { _, lang -> switchedLang = lang },
                    onSetReaderTheme = { toggledTheme = it },
                    onSetFontSize = {},
                    onSetUseSerif = {},
                    onSetFullScreen = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("reader_tap_surface").performTouchInput { click(center) }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("reader_next_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 of 5").assertIsDisplayed()

        composeRule.onNodeWithTag("reader_bookmark_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("Bookmark should save active page index 1", 1, bookmarkedPage)
        assertEquals(com.example.data.local.BookLanguage.ENGLISH, bookmarkedLang)

        composeRule.onNodeWithTag("reader_theme_toggle_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("Quick toggle from Light should switch to Dark", ReaderThemeMode.DARK, toggledTheme)

        composeRule.onNodeWithTag("reader_prev_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 of 5").assertIsDisplayed()

        composeRule.onNodeWithTag("reader_language_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("Language pill should switch to Hinglish", com.example.data.local.BookLanguage.HINGLISH, switchedLang)
    }

    @Test
    fun `home screen hides promotional claims and shows clean library sections`() {
        val uiState = LumoraUiState(
            categories = listOf(sampleCategory),
            allBooks = listOf(sampleBook),
            isLoading = false,
        )

        composeRule.setContent {
            LumoraTheme(darkTheme = false) {
                HomeScreen(
                    uiState = uiState,
                    onBookClick = {},
                    onReadBook = {},
                    onCategoryClick = {},
                    onExploreAllClick = {},
                    onSearchClick = {},
                    onLibraryClick = {},
                    onSettingsClick = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("LUMORA").assertIsDisplayed()
        composeRule.onNodeWithText("Featured Books").assertIsDisplayed()
        composeRule.onNodeWithText("Categories").assertIsDisplayed()

        val forbidden = listOf("Offline Books", "50 / 50", "100% Offline", "Legally Licensed", "Complete Edition", "COMPLETE")
        forbidden.forEach { label ->
            val nodes = composeRule.onAllNodes(androidx.compose.ui.test.hasText(label, substring = true, ignoreCase = false))
                .fetchSemanticsNodes()
            assertFalse("Unexpected promotional label found on HomeScreen: $label", nodes.isNotEmpty())
        }
    }
}
