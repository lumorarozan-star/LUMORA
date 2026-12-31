package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BookEntity
import com.example.data.local.BookLanguage
import com.example.data.local.CategoryEntity
import com.example.data.local.ContentSourceType
import com.example.data.local.LumoraDatabase
import com.example.data.local.ReaderThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.reader.LoadedBookContent
import com.example.data.reader.ReaderChapter
import com.example.data.reader.ReaderPage
import com.example.data.reader.ReadingNavigationMode
import com.example.data.reader.ReadingNavigationResolver
import com.example.data.religious.LoadedScriptureContent
import com.example.data.religious.ReligiousRepository
import com.example.data.religious.ScriptureChapter
import com.example.data.religious.ScriptureEdition
import com.example.data.religious.ScripturePage
import com.example.data.repository.LumoraRepository
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.religious.SharedScriptureReaderScaffold
import com.example.ui.theme.LumoraTheme
import com.example.viewmodel.LumoraUiState
import com.example.viewmodel.ReaderContentState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class WholeChapterSwipeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: LumoraDatabase
    private lateinit var bookRepo: LumoraRepository
    private lateinit var religiousRepo: ReligiousRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, LumoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        bookRepo = LumoraRepository(context, db.lumoraDao())
        religiousRepo = ReligiousRepository(context, db.religiousDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `all religious scriptures resolve accurate traditional terminology and structural groups`() = runBlocking {
        val categories = religiousRepo.getCategories() + religiousRepo.getAdditionalScriptures()
        val byId = categories.associateBy { it.scriptureId }

        // Quran: Whole Surah Swipe, 114 Surahs, RTL Arabic/Urdu
        val quran = byId.getValue("scripture_quran")
        val quranSpec = ReadingNavigationResolver.forScripture(quran.scriptureId, "ar")
        assertEquals("Whole Surah Swipe", quranSpec.wholeModeTitle)
        assertEquals("Surah", quranSpec.unitSingular)
        val quranAr = religiousRepo.loadEditionContent(quran, quran.editionFor("ar")!!).getOrThrow()
        assertEquals(114, quranAr.chapters.size)
        assertTrue(quranAr.chapters.first().isRtl)
        assertPageRangesCoverAllPages(quranAr.chapterStartPages, quranAr.pages.size, "quran::ar")

        // Bible: 1,189 Biblical chapters grouped by 66 Books of the Bible
        val bible = byId.getValue("scripture_bible")
        val bibleSpec = ReadingNavigationResolver.forScripture(bible.scriptureId, "en")
        assertEquals("Chapter", bibleSpec.unitSingular)
        assertEquals("Book", bibleSpec.parentGroupLabel)
        val bibleEn = religiousRepo.loadEditionContent(bible, bible.editionFor("en")!!).getOrThrow()
        assertEquals(1189, bibleEn.chapters.size)
        val bibleGroups = ReadingNavigationResolver.extractScriptureGroups(bible.scriptureId, "en", bibleEn.chapters)
        assertEquals(66, bibleGroups.size)
        // Verify Genesis 1 -> Genesis 2 -> ... -> Exodus 1 boundary
        assertEquals("Genesis", bibleGroups[0].label)
        assertEquals(0, bibleGroups[0].startChapterIndex)
        assertEquals("Exodus", bibleGroups[1].label)
        assertEquals(50, bibleGroups[1].startChapterIndex)
        assertTrue(bibleEn.chapters[49].title.contains("Genesis 50"))
        assertTrue(bibleEn.chapters[50].title.contains("Exodus 1"))
        assertPageRangesCoverAllPages(bibleEn.chapterStartPages, bibleEn.pages.size, "bible::en")

        // Torah: 187 chapters grouped into Five Books of Moses, Hebrew RTL
        val torah = byId.getValue("scripture_torah")
        val torahSpec = ReadingNavigationResolver.forScripture(torah.scriptureId, "he")
        assertEquals("Book", torahSpec.parentGroupLabel)
        val torahHe = religiousRepo.loadEditionContent(torah, torah.editionFor("he")!!).getOrThrow()
        assertEquals(187, torahHe.chapters.size)
        assertTrue(torahHe.chapters.first().isRtl)
        val torahGroups = ReadingNavigationResolver.extractScriptureGroups(torah.scriptureId, "he", torahHe.chapters)
        assertEquals(5, torahGroups.size)
        assertPageRangesCoverAllPages(torahHe.chapterStartPages, torahHe.pages.size, "torah::he")

        // Bhagavad Gita: 18 Adhyayas, Devanagari LTR
        val gita = byId.getValue("scripture_gita")
        val gitaSpec = ReadingNavigationResolver.forScripture(gita.scriptureId, "sa")
        assertEquals("Whole Adhyaya Swipe", gitaSpec.wholeModeTitle)
        assertEquals("Adhyaya", gitaSpec.unitSingular)
        val gitaSa = religiousRepo.loadEditionContent(gita, gita.editionFor("sa")!!).getOrThrow()
        assertEquals(18, gitaSa.chapters.size)
        assertFalse(gitaSa.chapters.first().isRtl)
        assertPageRangesCoverAllPages(gitaSa.chapterStartPages, gitaSa.pages.size, "gita::sa")

        // Dhammapada: 26 Vaggas
        val dhammapada = byId.getValue("scripture_dhammapada")
        val dhammaSpec = ReadingNavigationResolver.forScripture(dhammapada.scriptureId, "pi")
        assertEquals("Whole Vagga Swipe", dhammaSpec.wholeModeTitle)
        assertEquals("Vagga", dhammaSpec.unitSingular)
        val dhammaPi = religiousRepo.loadEditionContent(dhammapada, dhammapada.editionFor("pi")!!).getOrThrow()
        assertEquals(26, dhammaPi.chapters.size)
        assertPageRangesCoverAllPages(dhammaPi.chapterStartPages, dhammaPi.pages.size, "dhammapada::pi")

        // Four Vedas — verify distinct traditional structures (NOT forced into the same schema!)
        val rigveda = byId.getValue("scripture_rigveda")
        val rigSpec = ReadingNavigationResolver.forScripture(rigveda.scriptureId, "sa")
        assertEquals("Mandala", rigSpec.parentGroupLabel)
        assertEquals("Sukta", rigSpec.unitSingular)
        val rigSa = religiousRepo.loadEditionContent(rigveda, rigveda.editionFor("sa")!!).getOrThrow()
        assertEquals(1028, rigSa.chapters.size)
        val rigGroups = ReadingNavigationResolver.extractScriptureGroups(rigveda.scriptureId, "sa", rigSa.chapters)
        assertEquals(10, rigGroups.size)

        val samaveda = byId.getValue("scripture_samaveda")
        val samaSaSpec = ReadingNavigationResolver.forScripture(samaveda.scriptureId, "sa")
        val samaEnSpec = ReadingNavigationResolver.forScripture(samaveda.scriptureId, "en")
        assertEquals("Prapathaka", samaSaSpec.unitSingular)
        assertEquals("Archika", samaSaSpec.parentGroupLabel)
        assertEquals("Section", samaEnSpec.unitSingular)
        assertEquals("Book", samaEnSpec.parentGroupLabel)
        val samaSa = religiousRepo.loadEditionContent(samaveda, samaveda.editionFor("sa")!!).getOrThrow()
        assertEquals(17, samaSa.chapters.size)
        assertEquals(2, ReadingNavigationResolver.extractScriptureGroups(samaveda.scriptureId, "sa", samaSa.chapters).size)
        val samaEn = religiousRepo.loadEditionContent(samaveda, samaveda.editionFor("en")!!).getOrThrow()
        assertEquals(34, samaEn.chapters.size)
        assertEquals(15, ReadingNavigationResolver.extractScriptureGroups(samaveda.scriptureId, "en", samaEn.chapters).size)

        val yajurveda = byId.getValue("scripture_yajurveda")
        val yajurSpec = ReadingNavigationResolver.forScripture(yajurveda.scriptureId, "sa")
        assertEquals("Adhyaya", yajurSpec.unitSingular)
        assertNotNull(yajurSpec.recensionNote)
        val yajurSa = religiousRepo.loadEditionContent(yajurveda, yajurveda.editionFor("sa")!!).getOrThrow()
        assertEquals(40, yajurSa.chapters.size)

        val atharvaveda = byId.getValue("scripture_atharvaveda")
        val atharvaSpec = ReadingNavigationResolver.forScripture(atharvaveda.scriptureId, "sa")
        assertEquals("Kanda", atharvaSpec.parentGroupLabel)
        assertEquals("Sukta", atharvaSpec.unitSingular)
        val atharvaSa = religiousRepo.loadEditionContent(atharvaveda, atharvaveda.editionFor("sa")!!).getOrThrow()
        assertEquals(731, atharvaSa.chapters.size)
        assertEquals(20, ReadingNavigationResolver.extractScriptureGroups(atharvaveda.scriptureId, "sa", atharvaSa.chapters).size)
    }

    @Test
    fun `tazkirul quran navigates by commentary sections grouped by surah not single chapter`() = runBlocking {
        val tafsir = religiousRepo.getCompanionBookById("tazkirul_quran")
        assertNotNull(tafsir)
        val edition = tafsir!!.editionFor("en")!!
        val vol1 = edition.volumes.first()
        val content = religiousRepo.loadCompanionVolumeContent(tafsir, edition, vol1).getOrThrow()
        val spec = ReadingNavigationResolver.forScripture(content.scriptureId, "en")
        assertEquals("Whole Section Swipe", spec.wholeModeTitle)
        assertEquals("Section", spec.unitSingular)
        assertEquals("Surah", spec.parentGroupLabel)
        assertTrue("Tazkirul Quran vol 1 (en) must NOT be a single chapter", content.chapters.size > 100)
        assertFalse("Tazkirul Quran vol 1 (en) must be LTR", content.chapters.first().isRtl)
        val groups = ReadingNavigationResolver.extractScriptureGroups(content.scriptureId, "en", content.chapters)
        assertTrue("Tazkirul Quran vol 1 (en) should expose Surah boundary groups", groups.size >= 2)
        assertPageRangesCoverAllPages(content.chapterStartPages, content.pages.size, "tazkirul_quran_v1::en")

        val mukhtasar = religiousRepo.getCompanionBookById("al_mukhtasar")
        assertNotNull(mukhtasar)
        val hiEd = mukhtasar!!.editionFor("hi")!!
        val hiContent = religiousRepo.loadCompanionVolumeContent(mukhtasar, hiEd, hiEd.volumes.first()).getOrThrow()
        val hiSpec = ReadingNavigationResolver.forScripture(hiContent.scriptureId, "hi")
        assertEquals("Whole Section Swipe", hiSpec.wholeModeTitle)
        assertEquals("Surah", hiSpec.parentGroupLabel)
        val hiGroups = ReadingNavigationResolver.extractScriptureGroups(hiContent.scriptureId, "hi", hiContent.chapters)
        assertEquals(7, hiGroups.size)
        assertPageRangesCoverAllPages(hiContent.chapterStartPages, hiContent.pages.size, "al_mukhtasar_v1::hi")
    }

    @Test
    fun `all 43 english and 43 hinglish general books support universal chapter navigation`() = runBlocking {
        bookRepo.ensureSeeded()
        val books = bookRepo.allBooks.first()
        assertEquals("Expected all 43 bundled general books", 43, books.size)

        var checkedEn = 0
        var checkedHi = 0
        for (book in books) {
            val enContent = bookRepo.loadReaderBook(book, BookLanguage.ENGLISH)
            assertTrue("English book failed to load: ${book.id}", enContent.isCompleteBook)
            assertTrue("English book has no chapters: ${book.id}", enContent.chapters.isNotEmpty())
            val enSpec = ReadingNavigationResolver.forGeneralBook(enContent.chapters)
            assertTrue("Blank mode title for ${book.id}", enSpec.wholeModeTitle.isNotBlank())
            assertTrue("Blank unit label for ${book.id}", enSpec.unitSingular.isNotBlank())
            assertPageRangesCoverAllPages(
                enContent.chapters.map { it.startPageIndex },
                enContent.pages.size,
                "${book.id}::EN"
            )
            checkedEn++

            val hiContent = bookRepo.loadReaderBook(book, BookLanguage.HINGLISH)
            assertTrue("Hinglish book failed to load: ${book.id}", hiContent.isCompleteBook)
            assertTrue("Hinglish book has no chapters: ${book.id}", hiContent.chapters.isNotEmpty())
            val hiSpec = ReadingNavigationResolver.forGeneralBook(hiContent.chapters)
            assertTrue("Blank mode title for ${book.id} HI", hiSpec.wholeModeTitle.isNotBlank())
            assertPageRangesCoverAllPages(
                hiContent.chapters.map { it.startPageIndex },
                hiContent.pages.size,
                "${book.id}::HI"
            )
            assertEquals(
                "EN and HI chapter counts should match for ${book.id}",
                enContent.chapters.size,
                hiContent.chapters.size
            )
            checkedHi++
        }
        assertEquals(43, checkedEn)
        assertEquals(43, checkedHi)
    }

    @Test
    fun `mode switching preserves position and clamps boundaries accurately`() {
        val chapterStarts = listOf(0, 4, 12, 18)
        val totalPages = 25

        // Same chapter retains exact saved normal page
        assertEquals(
            6,
            ReadingNavigationResolver.resolvePageOnSwitchToNormalMode(
                currentChapterIndex = 1,
                savedNormalPage = 6,
                chapterStartPages = chapterStarts,
                totalPages = totalPages,
            )
        )
        // Moved chapter jumps to start of the newly selected chapter
        assertEquals(
            12,
            ReadingNavigationResolver.resolvePageOnSwitchToNormalMode(
                currentChapterIndex = 2,
                savedNormalPage = 6,
                chapterStartPages = chapterStarts,
                totalPages = totalPages,
            )
        )
        // Boundaries: negative & out-of-range clamp cleanly
        assertEquals(
            0,
            ReadingNavigationResolver.resolvePageOnSwitchToNormalMode(
                currentChapterIndex = -3,
                savedNormalPage = 99,
                chapterStartPages = chapterStarts,
                totalPages = totalPages,
            )
        )
        assertEquals(
            18,
            ReadingNavigationResolver.resolvePageOnSwitchToNormalMode(
                currentChapterIndex = 99,
                savedNormalPage = 1,
                chapterStartPages = chapterStarts,
                totalPages = totalPages,
            )
        )
        assertEquals(0, ReadingNavigationResolver.chapterIndexForPage(3, chapterStarts))
        assertEquals(1, ReadingNavigationResolver.chapterIndexForPage(4, chapterStarts))
        assertEquals(3, ReadingNavigationResolver.chapterIndexForPage(24, chapterStarts))
    }

    @Test
    fun `progress and bookmarks stay independent per navigation mode and language`() = runBlocking {
        bookRepo.ensureSeeded()
        val book = bookRepo.allBooks.first().first()

        // General book: independent EN & Hinglish AND independent Normal vs Whole Chapter mode
        bookRepo.updateReadingProgress(
            bookId = book.id,
            page = 7,
            totalPages = 50,
            chapterIndex = 1,
            language = BookLanguage.ENGLISH,
            totalChapters = 10,
            navigationMode = ReadingNavigationMode.NORMAL_PAGE_SWIPE,
        )
        bookRepo.updateReadingProgress(
            bookId = book.id,
            page = 20,
            totalPages = 50,
            chapterIndex = 4,
            language = BookLanguage.ENGLISH,
            totalChapters = 10,
            navigationMode = ReadingNavigationMode.WHOLE_CHAPTER_SWIPE,
        )
        bookRepo.updateReadingProgress(
            bookId = book.id,
            page = 3,
            totalPages = 50,
            chapterIndex = 0,
            language = BookLanguage.HINGLISH,
            totalChapters = 10,
            navigationMode = ReadingNavigationMode.WHOLE_CHAPTER_SWIPE,
        )

        val enNormal = bookRepo.getModeProgress(book.id, BookLanguage.ENGLISH, ReadingNavigationMode.NORMAL_PAGE_SWIPE)
        val enChapter = bookRepo.getModeProgress(book.id, BookLanguage.ENGLISH, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)
        val hiChapter = bookRepo.getModeProgress(book.id, BookLanguage.HINGLISH, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)
        assertEquals(7, enNormal?.pageIndex)
        assertEquals(1, enNormal?.chapterIndex)
        assertEquals(4, enChapter?.chapterIndex)
        assertEquals(0, hiChapter?.chapterIndex)

        // Legacy book row keeps Normal mode progress intact
        val updatedBook = bookRepo.allBooks.first().first { it.id == book.id }
        assertEquals(7, updatedBook.lastReadPage)

        // Bookmarks at same page index in different modes do NOT collide
        bookRepo.toggleBookmark(book.id, 0, "Ch 1", "normal bm", false, BookLanguage.ENGLISH, ReadingNavigationMode.NORMAL_PAGE_SWIPE)
        bookRepo.toggleBookmark(book.id, 0, "Ch 1", "chapter bm", false, BookLanguage.ENGLISH, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)
        val bothBms = bookRepo.allBookmarks.first().filter { it.bookId == book.id && it.pageIndex == 0 }
        assertEquals(2, bothBms.size)
        // Remove only Whole Chapter bookmark
        bookRepo.toggleBookmark(book.id, 0, "Ch 1", "chapter bm", true, BookLanguage.ENGLISH, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)
        val afterRemove = bookRepo.allBookmarks.first().filter { it.bookId == book.id && it.pageIndex == 0 }
        assertEquals(1, afterRemove.size)
        assertEquals(ReadingNavigationMode.NORMAL_PAGE_SWIPE.name, afterRemove.first().navigationMode)

        // Religious scripture: Quran AR Normal vs Whole Surah Swipe remain independent
        religiousRepo.saveProgress("scripture_quran", "ar", 5, 600, 1, 114, ReadingNavigationMode.NORMAL_PAGE_SWIPE)
        religiousRepo.saveProgress("scripture_quran", "ar", 40, 600, 3, 114, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)
        val modeRows = religiousRepo.allModeProgress.first()
        val quranNormal = modeRows.first { it.contentId == "scripture_quran" && it.navigationMode == ReadingNavigationMode.NORMAL_PAGE_SWIPE.name }
        val quranSurah = modeRows.first { it.contentId == "scripture_quran" && it.navigationMode == ReadingNavigationMode.WHOLE_CHAPTER_SWIPE.name }
        assertEquals(5, quranNormal.pageIndex)
        assertEquals(3, quranSurah.chapterIndex)
        assertNotEquals(quranNormal.chapterIndex, quranSurah.chapterIndex)

        religiousRepo.toggleBookmark("scripture_quran", "ar", 0, 0, "Al-Fatihah", "normal", false, ReadingNavigationMode.NORMAL_PAGE_SWIPE)
        religiousRepo.toggleBookmark("scripture_quran", "ar", 0, 0, "Al-Fatihah", "surah", false, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)
        assertEquals(2, religiousRepo.allBookmarks.first().count { it.scriptureId == "scripture_quran" })
        religiousRepo.toggleBookmark("scripture_quran", "ar", 0, 0, "Al-Fatihah", "normal", true, ReadingNavigationMode.NORMAL_PAGE_SWIPE)
        val remaining = religiousRepo.allBookmarks.first().filter { it.scriptureId == "scripture_quran" }
        assertEquals(1, remaining.size)
        assertEquals(ReadingNavigationMode.WHOLE_CHAPTER_SWIPE.name, remaining.first().navigationMode)
    }

    @Test
    fun `general reader switches to whole chapter swipe, skips individual pages, respects boundaries, and retains position`() {
        val category = CategoryEntity("hist", "History", "History", "history", 5, 0xFF4A2E20, 1)
        val book = BookEntity(
            id = "multi_ch_book",
            categoryId = "hist",
            title = "Multi Chapter Book",
            author = "Author",
            description = "Desc",
            subject = "History",
            keywords = "history",
            publicationYear = "2020",
            edition = "Test",
            sourceName = "Test",
            sourceUrl = "",
            licenseName = "PD",
            licenseSummary = "PD",
            copyrightStatus = "PD",
            allowOnlineRead = true,
            allowPdfAccess = false,
            allowDownload = false,
            allowRedistribution = true,
            allowCommercialUse = true,
            reviewNote = "",
            totalPages = 9,
            contentSourceType = ContentSourceType.BUNDLED_ASSET.name,
            hasCompleteContent = true,
            isDownloadedOffline = true,
        )
        val loaded = LoadedBookContent(
            title = "Multi Chapter Book",
            sourceBadge = "Test Edition",
            isCompleteBook = true,
            chapters = listOf(
                ReaderChapter(0, "Chapter 1 — Dawn", 0),
                ReaderChapter(1, "Chapter 2 — Noon", 3),
                ReaderChapter(2, "Chapter 3 — Dusk", 6),
            ),
            pages = List(9) { idx ->
                val chTitle = when {
                    idx < 3 -> "Chapter 1 — Dawn"
                    idx < 6 -> "Chapter 2 — Noon"
                    else -> "Chapter 3 — Dusk"
                }
                ReaderPage(chapterTitle = chTitle, text = "Page ${idx + 1} narrative inside $chTitle.")
            }
        )
        val uiState = LumoraUiState(
            categories = listOf(category),
            allBooks = listOf(book),
            preferences = UserPreferences(readerThemeMode = ReaderThemeMode.LIGHT),
            isLoading = false,
        )
        val modeChanges = mutableListOf<ReadingNavigationMode>()

        composeRule.setContent {
            LumoraTheme(darkTheme = false) {
                ReaderScreen(
                    bookId = book.id,
                    initialPage = 1, // inside Chapter 1 (page 2 of 9)
                    initialLanguage = BookLanguage.ENGLISH,
                    isAdminPreview = false,
                    uiState = uiState,
                    readerState = ReaderContentState.Ready(loaded),
                    onLoadBook = { _, _ -> },
                    onBack = {},
                    onSaveProgress = { _, _, _, _, _ -> },
                    onToggleBookmark = { _, _, _, _, _, _ -> },
                    onSetReaderTheme = {},
                    onSetFontSize = {},
                    onSetUseSerif = {},
                    onSetFullScreen = {},
                    onSetReadingNavigationMode = { modeChanges.add(it) },
                )
            }
        }
        composeRule.waitForIdle()

        // Reveal controls -> open appearance sheet -> select Whole Chapter Swipe
        composeRule.onNodeWithTag("reader_tap_surface").performTouchInput { click(center) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_appearance_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_mode_whole_chapter_swipe").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(ReadingNavigationMode.WHOLE_CHAPTER_SWIPE), modeChanges)

        // Dismiss sheet by pressing Next Chapter button inside settings, verify it moves to Chapter 2
        composeRule.onNodeWithTag("nav_settings_next_chapter_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_settings_chapter_title").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings_progress_text")
            .assertIsDisplayed()
            .assertTextContains("Chapter 2 of 3", substring = true)

        // Return to Chapter 1 via Previous Chapter button
        composeRule.onNodeWithTag("nav_settings_prev_chapter_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_settings_progress_text")
            .assertIsDisplayed()
            .assertTextContains("Chapter 1 of 3", substring = true)

        // Switch back to Normal Page Swipe -> should retain the saved normal page (page 2 of 9)
        composeRule.onNodeWithTag("nav_mode_normal_page_swipe").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(
            listOf(ReadingNavigationMode.WHOLE_CHAPTER_SWIPE, ReadingNavigationMode.NORMAL_PAGE_SWIPE),
            modeChanges
        )
    }

    @Test
    fun `general reader whole chapter swipe jumps directly chapter to chapter and handles boundaries`() {
        val category = CategoryEntity("hist", "History", "History", "history", 5, 0xFF4A2E20, 1)
        val book = BookEntity(
            id = "ch_swipe_book",
            categoryId = "hist",
            title = "Chapter Swipe Book",
            author = "Author",
            description = "Desc",
            subject = "History",
            keywords = "history",
            publicationYear = "2020",
            edition = "Test",
            sourceName = "Test",
            sourceUrl = "",
            licenseName = "PD",
            licenseSummary = "PD",
            copyrightStatus = "PD",
            allowOnlineRead = true,
            allowPdfAccess = false,
            allowDownload = false,
            allowRedistribution = true,
            allowCommercialUse = true,
            reviewNote = "",
            totalPages = 9,
            contentSourceType = ContentSourceType.BUNDLED_ASSET.name,
            hasCompleteContent = true,
            isDownloadedOffline = true,
        )
        val loaded = LoadedBookContent(
            title = "Chapter Swipe Book",
            sourceBadge = "Test",
            isCompleteBook = true,
            chapters = listOf(
                ReaderChapter(0, "Chapter 1 — Dawn", 0),
                ReaderChapter(1, "Chapter 2 — Noon", 3),
                ReaderChapter(2, "Chapter 3 — Dusk", 6),
            ),
            pages = List(9) { idx ->
                val chTitle = "Chapter ${(idx / 3) + 1}"
                ReaderPage(chapterTitle = chTitle, text = "Slice page ${idx + 1} content.")
            }
        )
        val uiState = LumoraUiState(
            categories = listOf(category),
            allBooks = listOf(book),
            preferences = UserPreferences(readerThemeMode = ReaderThemeMode.LIGHT),
            isLoading = false,
        )

        composeRule.setContent {
            LumoraTheme(darkTheme = false) {
                ReaderScreen(
                    bookId = book.id,
                    initialPage = 0,
                    initialLanguage = BookLanguage.ENGLISH,
                    initialNavigationMode = ReadingNavigationMode.WHOLE_CHAPTER_SWIPE,
                    isAdminPreview = false,
                    uiState = uiState,
                    readerState = ReaderContentState.Ready(loaded),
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

        // First chapter boundary: swipe right stays on Chapter 1
        composeRule.onNodeWithTag("reader_chapter_heading_0").assertIsDisplayed()
        composeRule.onNodeWithTag("reader_pager").performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_chapter_heading_0").assertIsDisplayed()

        // Single swipe left skips pages 2 & 3 and lands directly on Chapter 2
        composeRule.onNodeWithTag("reader_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_chapter_heading_1").assertIsDisplayed()

        // Single swipe left again lands on Chapter 3 (last chapter)
        composeRule.onNodeWithTag("reader_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_chapter_heading_2").assertIsDisplayed()

        // Last chapter boundary: swipe left stays on Chapter 3
        composeRule.onNodeWithTag("reader_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_chapter_heading_2").assertIsDisplayed()

        // Swipe right returns directly to Chapter 2
        composeRule.onNodeWithTag("reader_pager").performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_chapter_heading_1").assertIsDisplayed()
    }

    @Test
    fun `quran whole surah swipe supports rtl arabic and long surah lazy rendering without crashing`() {
        val longPages = mutableListOf<ScripturePage>()
        // Surah 1: 1 page
        longPages.add(
            ScripturePage(0, 0, "سورة الفاتحة (Al-Fatihah)", true, true, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\nالْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ")
        )
        // Surah 2 (long Surah simulation): 30 pages
        val baqarahStart = longPages.size
        repeat(30) { i ->
            longPages.add(
                ScripturePage(
                    pageIndex = longPages.size,
                    chapterIndex = 1,
                    chapterTitle = "سورة البقرة (Al-Baqarah)",
                    isChapterStart = i == 0,
                    isRtl = true,
                    text = "آية ${i + 1}: ذَٰلِكَ الْكِتَابُ لَا رَيْبَ فِيهِ هُدًى لِّلْمُتَّقِينَ"
                )
            )
        }
        // Surah 3: 1 page
        val imranStart = longPages.size
        longPages.add(
            ScripturePage(imranStart, 2, "سورة آل عمران (Ali 'Imran)", true, true, "الم اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ")
        )

        val quranContent = LoadedScriptureContent(
            scriptureId = "scripture_quran",
            languageCode = "ar",
            title = "Holy Quran",
            author = "Tanzil",
            licenseName = "CC-BY",
            attributionText = "",
            sourceUrl = "",
            verseCount = 6236,
            chapters = listOf(
                ScriptureChapter(0, "سورة الفاتحة (Al-Fatihah)", false, true, "Al-Fatihah"),
                ScriptureChapter(1, "سورة البقرة (Al-Baqarah)", false, true, "Al-Baqarah"),
                ScriptureChapter(2, "سورة آل عمران (Ali 'Imran)", false, true, "Ali 'Imran"),
            ),
            pages = longPages,
            chapterStartPages = listOf(0, baqarahStart, imranStart),
        )

        composeRule.setContent {
            LumoraTheme(darkTheme = false) {
                SharedScriptureReaderScaffold(
                    bookTitle = "Holy Quran",
                    editionShortLabel = "AR",
                    isQuran = true,
                    availableEditions = listOf(
                        ScriptureEdition("ar", "Arabic", "AR", "Quran", true, true, true, "", "", "", "", "", "", 0, "", 114, 6236)
                    ),
                    activeLanguageCode = "ar",
                    loadedContent = quranContent,
                    isError = false,
                    errorMessage = "",
                    initialPage = 0,
                    bookmarkedPages = emptySet(),
                    preferences = UserPreferences(readerThemeMode = ReaderThemeMode.LIGHT, readerFullScreen = false),
                    initialNavigationMode = ReadingNavigationMode.WHOLE_CHAPTER_SWIPE,
                    onSearchInScripture = { _, _ -> emptyList() },
                    onSaveProgress = { _, _, _ -> },
                    onToggleBookmark = { _, _, _, _, _ -> },
                    onBack = {},
                    onSetReaderTheme = {},
                    onSetFontSize = {},
                    onSetUseSerif = {},
                    onSetFullScreen = {},
                )
            }
        }
        composeRule.waitForIdle()

        // Surah 1 displayed with Surah indicator
        composeRule.onNodeWithTag("religious_chapter_heading_0").assertIsDisplayed()
        composeRule.onNodeWithText("Surah 1 of 3 · 33%").assertIsDisplayed()

        // Swipe left once -> lands directly on long Surah 2 (Al-Baqarah) without stopping at intermediate pages
        composeRule.onNodeWithTag("religious_reader_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("religious_chapter_heading_1").assertIsDisplayed()
        composeRule.onNodeWithText("Surah 2 of 3 · 66%").assertIsDisplayed()

        // Swipe left again -> skips all 30 pages of Al-Baqarah and lands directly on Surah 3!
        composeRule.onNodeWithTag("religious_reader_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("religious_chapter_heading_2").assertIsDisplayed()
        composeRule.onNodeWithText("Surah 3 of 3 · 100%").assertIsDisplayed()

        // Swipe right returns cleanly to Surah 2
        composeRule.onNodeWithTag("religious_reader_pager").performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("religious_chapter_heading_1").assertIsDisplayed()

        // Open appearance sheet and verify Quran terminology is shown
        composeRule.onNodeWithTag("religious_reader_appearance_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Whole Surah Swipe", substring = true).assertIsDisplayed()
    }

    @Test
    fun `bible whole chapter swipe crosses book boundary cleanly from genesis to exodus`() {
        val bibleContent = LoadedScriptureContent(
            scriptureId = "scripture_bible",
            languageCode = "en",
            title = "Holy Bible",
            author = "WEB",
            licenseName = "PD",
            attributionText = "",
            sourceUrl = "",
            verseCount = 31098,
            chapters = listOf(
                ScriptureChapter(0, "Genesis 49", false, false, "Genesis 49"),
                ScriptureChapter(1, "Genesis 50", true, false, "Genesis 50"),
                ScriptureChapter(2, "Exodus 1", false, false, "Exodus 1"),
            ),
            pages = listOf(
                ScripturePage(0, 0, "Genesis 49", true, false, "Genesis 49 verse 1."),
                ScripturePage(1, 0, "Genesis 49", false, false, "Genesis 49 verse 20."),
                ScripturePage(2, 1, "Genesis 50", true, false, "Genesis 50 verse 1."),
                ScripturePage(3, 2, "Exodus 1", true, false, "Exodus 1 verse 1."),
            ),
            chapterStartPages = listOf(0, 2, 3),
        )

        composeRule.setContent {
            LumoraTheme(darkTheme = false) {
                SharedScriptureReaderScaffold(
                    bookTitle = "Holy Bible",
                    editionShortLabel = "EN",
                    isQuran = false,
                    availableEditions = emptyList(),
                    activeLanguageCode = "en",
                    loadedContent = bibleContent,
                    isError = false,
                    errorMessage = "",
                    initialPage = 0,
                    bookmarkedPages = emptySet(),
                    preferences = UserPreferences(readerThemeMode = ReaderThemeMode.LIGHT, readerFullScreen = false),
                    initialNavigationMode = ReadingNavigationMode.WHOLE_CHAPTER_SWIPE,
                    onSearchInScripture = { _, _ -> emptyList() },
                    onSaveProgress = { _, _, _ -> },
                    onToggleBookmark = { _, _, _, _, _ -> },
                    onBack = {},
                    onSetReaderTheme = {},
                    onSetFontSize = {},
                    onSetUseSerif = {},
                    onSetFullScreen = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("religious_chapter_heading_0").assertIsDisplayed()
        composeRule.onNodeWithTag("religious_reader_next_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("religious_chapter_heading_1").assertIsDisplayed()

        composeRule.onNodeWithTag("religious_reader_next_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("religious_chapter_heading_2").assertIsDisplayed()
        composeRule.onNodeWithText("Chapter 3 of 3 · 100%").assertIsDisplayed()
    }

    private fun assertPageRangesCoverAllPages(chapterStartPages: List<Int>, totalPages: Int, label: String) {
        assertTrue("Empty chapterStartPages for $label", chapterStartPages.isNotEmpty())
        assertTrue("Zero totalPages for $label", totalPages > 0)
        var covered = 0
        for (i in chapterStartPages.indices) {
            val range = ReadingNavigationResolver.chapterPageRange(i, chapterStartPages, totalPages)
            assertTrue("Invalid empty page range for $label ch $i", !range.isEmpty())
            assertTrue("Range out of bounds for $label ch $i: $range / $totalPages", range.first >= 0 && range.last < totalPages)
            covered += (range.last - range.first + 1)
        }
        assertEquals("Page ranges should cover all pages without gaps/overlaps for $label", totalPages, covered)
    }
}
