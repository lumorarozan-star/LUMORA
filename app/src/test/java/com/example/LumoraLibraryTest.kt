package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BookEntity
import com.example.data.local.ContentSourceType
import com.example.data.local.LumoraDatabase
import com.example.data.repository.LumoraRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LumoraLibraryTest {

    private lateinit var context: Context
    private lateinit var db: LumoraDatabase
    private lateinit var repository: LumoraRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, LumoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LumoraRepository(context, db.lumoraDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `manifest seeds exactly 10 categories and 43 complete bilingual offline books`() = runBlocking {
        repository.ensureSeeded()

        val categories = repository.categories.first()
        val books = repository.allBooks.first()

        assertEquals("Expected exactly 10 categories", 10, categories.size)
        assertEquals("Expected exactly 43 books", 43, books.size)

        val expectedCategoryCounts = mapOf(
            "business" to 5,
            "finance" to 5,
            "science_tech" to 3,
            "psychology" to 4,
            "history" to 3,
            "space_astronomy" to 4,
            "medicine" to 4,
            "politics_governance" to 5,
            "engineering" to 5,
            "nature_environment" to 5,
        )
        val byCategory = books.groupBy { it.categoryId }
        categories.forEach { category ->
            val count = byCategory[category.id]?.size ?: 0
            assertEquals("Category ${category.id} targetBookCount mismatch", expectedCategoryCounts[category.id], category.targetBookCount)
            assertEquals("Category ${category.id} book count mismatch", expectedCategoryCounts[category.id], count)
        }

        val removedIds = setOf(
            "sci_biology_2e",
            "sci_college_physics_2e",
            "psy_william_james",
            "his_gibbon_rome",
            "his_outline_history",
            "spc_astronomy_2e",
            "med_anatomy_2e",
        )
        assertTrue("No removed untranslated book may exist", books.none { it.id in removedIds })

        // Verify metadata integrity across all 43 books
        books.forEach { book ->
            assertTrue("Book ${book.id} should be published", book.isPublished)
            assertTrue("Book ${book.id} should be marked complete", book.hasCompleteContent)
            assertTrue("Book ${book.id} should have complete Hinglish edition", book.hasCompleteHinglish)
            assertTrue("Book ${book.id} should be marked offline", book.isDownloadedOffline)
            assertFalse("Book ${book.id} must NOT expose download button", book.allowDownload)
            assertTrue("Book ${book.id} must have non-blank assetPath", !book.assetPath.isNullOrBlank())
            assertTrue("Book ${book.id} must have non-blank hinglishAssetPath", !book.hinglishAssetPath.isNullOrBlank())
            assertTrue("Book ${book.id} must have non-blank title", book.title.isNotBlank())
            assertTrue("Book ${book.id} must have non-blank author", book.author.isNotBlank())
            assertTrue("Book ${book.id} must have non-blank licenseName", book.licenseName.isNotBlank())
            assertTrue("Book ${book.id} must have rightsVerified=true", book.rightsVerified)
        }
    }

    @Test
    fun `all 43 bundled books open completely offline with real content`() = runBlocking {
        repository.ensureSeeded()
        val books = repository.allBooks.first()
        assertEquals(43, books.size)

        var totalChapters = 0
        var totalPages = 0

        books.forEach { book ->
            val rawChapters = com.example.data.reader.BookContentLoader.loadAssetChapters(context, book.id, book.assetPath!!)
            assertTrue("loadAssetChapters returned 0 for ${book.id} (${book.assetPath})", rawChapters.isNotEmpty())
            val loaded = repository.loadReaderBook(book)
            assertTrue("Book ${book.id} (${book.title}) must report isCompleteBook=true", loaded.isCompleteBook)
            assertTrue("Book ${book.id} must have at least 1 chapter", loaded.chapters.isNotEmpty())
            assertTrue("Book ${book.id} must have at least 1 page", loaded.pages.isNotEmpty())
            assertFalse(
                "Book ${book.id} must never display unavailable notice",
                loaded.pages.first().text.contains("CONTENT NOT YET LOADED")
            )
            assertTrue(
                "Book ${book.id} first page must have non-blank text",
                loaded.pages.first().text.isNotBlank()
            )
            assertTrue(
                "Book ${book.id} last page must have non-blank text",
                loaded.pages.last().text.isNotBlank()
            )
            totalChapters += loaded.chapters.size
            totalPages += loaded.pages.size

            // Also verify lazy TOC extraction matches chapter count
            val toc = repository.loadTocForBook(book)
            assertEquals("TOC count mismatch for ${book.id}", loaded.chapters.size, toc.size)
        }

        assertTrue("Expected > 2000 total chapters across 43 books, got $totalChapters", totalChapters > 2000)
        assertTrue("Expected > 15000 total reader pages across 43 books, got $totalPages", totalPages > 15000)
    }

    @Test
    fun `legacy metadata-only books are removed while admin books and user progress are preserved`() = runBlocking {
        // Pre-insert legacy metadata-only placeholder and legacy Bacon sample
        val legacyPlaceholder = BookEntity(
            id = "some_old_legacy_id",
            categoryId = "business",
            title = "Old Metadata Placeholder",
            author = "Legacy Author",
            description = "Old placeholder",
            subject = "Business",
            keywords = "",
            publicationYear = "1900",
            edition = "1st",
            sourceName = "Legacy",
            sourceUrl = "",
            licenseName = "Public Domain",
            licenseSummary = "",
            copyrightStatus = "Public Domain",
            allowOnlineRead = false,
            allowPdfAccess = false,
            allowDownload = false,
            allowRedistribution = true,
            allowCommercialUse = true,
            reviewNote = "",
            contentSourceType = ContentSourceType.METADATA_ONLY.name,
            hasCompleteContent = false,
            isUserImported = false,
        )
        val adminCustom = BookEntity(
            id = "admin_custom_1",
            categoryId = "business",
            title = "ROZAN Custom Book",
            author = "Admin Author",
            description = "Added via Admin Book Manager",
            subject = "Business",
            keywords = "",
            publicationYear = "2026",
            edition = "1st",
            sourceName = "Admin Upload",
            sourceUrl = "",
            licenseName = "CC BY 4.0",
            licenseSummary = "",
            copyrightStatus = "Creative Commons",
            allowOnlineRead = true,
            allowPdfAccess = false,
            allowDownload = false,
            allowRedistribution = true,
            allowCommercialUse = true,
            reviewNote = "",
            contentSourceType = ContentSourceType.ADMIN_CHAPTERS.name,
            hasCompleteContent = true,
            isUserImported = true,
        )
        val staleRemovedBundled = BookEntity(
            id = "sci_biology_2e",
            categoryId = "science_tech",
            title = "Biology 2e",
            author = "OpenStax",
            description = "Removed untranslated book",
            subject = "Biology",
            keywords = "",
            publicationYear = "2018",
            edition = "2e",
            sourceName = "OpenStax",
            sourceUrl = "",
            licenseName = "CC BY-NC-SA 4.0",
            licenseSummary = "",
            copyrightStatus = "Open Educational Resource (Licensed)",
            allowOnlineRead = true,
            allowPdfAccess = false,
            allowDownload = false,
            allowRedistribution = true,
            allowCommercialUse = false,
            reviewNote = "",
            contentSourceType = ContentSourceType.BUNDLED_ASSET.name,
            hasCompleteContent = true,
            isUserImported = false,
        )
        db.lumoraDao().upsertBook(legacyPlaceholder)
        db.lumoraDao().upsertBook(staleRemovedBundled)
        db.lumoraDao().upsertBook(adminCustom)

        repository.ensureSeeded()

        val booksAfterSeed = repository.allBooks.first()
        assertEquals("Legacy placeholder & removed bundled book deleted; 43 manifest + 1 admin book = 44", 44, booksAfterSeed.size)
        assertNotNull(db.lumoraDao().getBookById("admin_custom_1"))
        assertEquals(null, db.lumoraDao().getBookById("some_old_legacy_id"))
        assertEquals(null, db.lumoraDao().getBookById("sci_biology_2e"))

        // Verify bookmark & reading progress survive a re-seed
        val target = booksAfterSeed.first { it.id != "admin_custom_1" }
        repository.updateReadingProgress(target.id, page = 12, totalPages = 300, chapterIndex = 2)
        repository.toggleBookmark(
            bookId = target.id,
            pageIndex = 12,
            chapterTitle = "Chapter 2",
            snippet = "Saved excerpt",
            currentlyBookmarked = false
        )
        repository.toggleFavorite(target)

        // Re-seed idempotently
        repository.ensureSeeded()

        val reloaded = db.lumoraDao().getBookById(target.id)
        assertNotNull(reloaded)
        assertEquals(12, reloaded!!.lastReadPage)
        assertEquals(2, reloaded.lastChapterIndex)
        assertTrue(reloaded.isFavorite)
        assertTrue(reloaded.isSavedInLibrary)

        val bookmarks = repository.allBookmarks.first()
        assertEquals(1, bookmarks.size)
        assertEquals(target.id, bookmarks.first().bookId)
        assertEquals(12, bookmarks.first().pageIndex)
    }

    @Test
    fun `all 43 books have unique matched alternative editorial covers`() = runBlocking {
        repository.ensureSeeded()
        val books = repository.allBooks.first()
        val specs = com.example.ui.components.bookCoverSpecsById

        assertEquals("Expected exactly 43 unique cover specs", 43, specs.size)
        assertEquals(
            "Every manifest book ID must have its own dedicated cover spec",
            books.map { it.id }.toSet(),
            specs.keys
        )
        // Ensure zero books share the exact same (layout, motif, primaryBg) tuple
        val visualSignatures = specs.values.map { "${it.layout}_${it.motif}_${it.primaryBg}" }.toSet()
        assertEquals("Every cover must be visually distinct", 43, visualSignatures.size)
    }

    @Test
    fun `all 43 books map to 43 unique bundled illustrated webp cover drawables`() = runBlocking {
        repository.ensureSeeded()
        val books = repository.allBooks.first()
        val covers = com.example.ui.components.illustratedCoverResById

        assertEquals("Expected exactly 43 illustrated cover entries", 43, covers.size)
        assertEquals(
            "Every manifest book ID must map to its own illustrated cover drawable",
            books.map { it.id }.toSet(),
            covers.keys
        )
        assertEquals(
            "No two books may reuse the same illustrated cover drawable resource ID",
            43,
            covers.values.toSet().size
        )
        covers.forEach { (bookId, resId) ->
            val entryName = context.resources.getResourceEntryName(resId)
            assertEquals("Drawable name mismatch for $bookId", "cover_$bookId", entryName)
        }
    }

    @Test
    fun `english and hinglish reading progress and bookmarks remain strictly independent`() = runBlocking {
        repository.ensureSeeded()
        val book = repository.allBooks.first().first()

        repository.updateReadingProgress(
            bookId = book.id,
            page = 42,
            totalPages = 350,
            chapterIndex = 4,
            language = com.example.data.local.BookLanguage.ENGLISH
        )
        repository.updateReadingProgress(
            bookId = book.id,
            page = 9,
            totalPages = 360,
            chapterIndex = 1,
            language = com.example.data.local.BookLanguage.HINGLISH
        )
        repository.toggleBookmark(
            bookId = book.id,
            pageIndex = 42,
            chapterTitle = "Ch 4 EN",
            snippet = "English passage",
            currentlyBookmarked = false,
            language = com.example.data.local.BookLanguage.ENGLISH
        )
        repository.toggleBookmark(
            bookId = book.id,
            pageIndex = 9,
            chapterTitle = "Ch 1 Hinglish",
            snippet = "Hinglish passage",
            currentlyBookmarked = false,
            language = com.example.data.local.BookLanguage.HINGLISH
        )

        // Re-seed idempotently to verify upgrade safety
        repository.ensureSeeded()

        val reloaded = db.lumoraDao().getBookById(book.id)!!
        assertEquals(42, reloaded.lastReadPage)
        assertEquals(4, reloaded.lastChapterIndex)
        assertEquals(9, reloaded.lastReadPageHinglish)
        assertEquals(1, reloaded.lastChapterIndexHinglish)

        val bookmarks = repository.allBookmarks.first()
        assertEquals(2, bookmarks.size)
        assertTrue(bookmarks.any { it.bookLanguage == com.example.data.local.BookLanguage.ENGLISH && it.pageIndex == 42 })
        assertTrue(bookmarks.any { it.bookLanguage == com.example.data.local.BookLanguage.HINGLISH && it.pageIndex == 9 })

        // Deleting English bookmark must leave Hinglish bookmark untouched
        repository.toggleBookmark(
            bookId = book.id,
            pageIndex = 42,
            chapterTitle = "Ch 4 EN",
            snippet = "English passage",
            currentlyBookmarked = true,
            language = com.example.data.local.BookLanguage.ENGLISH
        )
        val remaining = repository.allBookmarks.first()
        assertEquals(1, remaining.size)
        assertEquals(com.example.data.local.BookLanguage.HINGLISH, remaining.first().bookLanguage)
        assertEquals(9, remaining.first().pageIndex)
    }

    @Test
    fun `all 43 books have verified complete hinglish editions matching english chapters`() = runBlocking {
        repository.ensureSeeded()
        val books = repository.allBooks.first()
        val completeHinglish = books.filter { it.hasCompleteHinglish }
        assertEquals(43, books.size)
        assertEquals(43, completeHinglish.size)
        assertEquals(0, books.count { !it.hasCompleteHinglish })

        val devaRegex = Regex("[\\u0900-\\u097F]")
        for (hiBook in completeHinglish) {
            val enLoaded = repository.loadReaderBook(hiBook, com.example.data.local.BookLanguage.ENGLISH)
            val hiLoaded = repository.loadReaderBook(hiBook, com.example.data.local.BookLanguage.HINGLISH)
            assertTrue("${hiBook.id} Hinglish edition must be complete", hiLoaded.isCompleteBook)
            assertEquals(com.example.data.local.BookLanguage.HINGLISH, hiLoaded.language)
            assertEquals(
                "${hiBook.id}: English & Hinglish chapter counts must match exactly",
                enLoaded.chapters.size,
                hiLoaded.chapters.size
            )
            val allHinglishText = hiLoaded.chapters.joinToString(" ") { it.title } +
                " " + hiLoaded.pages.joinToString(" ") { it.text }
            assertFalse(
                "${hiBook.id}: Hinglish edition must contain zero Devanagari characters",
                devaRegex.containsMatchIn(allHinglishText)
            )
        }
    }

    @Test
    fun `about developer credit string matches exact required capitalization`() {
        val credit = context.getString(R.string.developer_credit)
        assertEquals("This application is developed by ROZAN", credit)
    }
}
