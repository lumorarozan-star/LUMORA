package com.example.data.repository

import android.content.Context
import com.example.data.local.BookEntity
import com.example.data.local.BookLanguage
import com.example.data.local.BookmarkEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.ContentSourceType
import com.example.data.local.LumoraDao
import com.example.data.local.LumoraSeedData
import com.example.data.local.ReadingModeProgressEntity
import com.example.data.reader.AssetTocItem
import com.example.data.reader.BookContentLoader
import com.example.data.reader.LoadedBookContent
import com.example.data.reader.ReadingNavigationMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray

class LumoraRepository(
    private val context: Context,
    private val dao: LumoraDao,
) {

    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val allBooks: Flow<List<BookEntity>> = dao.observeAllBooks()
    val allChapters: Flow<List<ChapterEntity>> = dao.observeAllChapters()
    val allBookmarks: Flow<List<BookmarkEntity>> = dao.observeAllBookmarks()
    val allModeProgress: Flow<List<ReadingModeProgressEntity>> = dao.observeAllModeProgress()

    fun observeBook(bookId: String): Flow<BookEntity?> = dao.observeBook(bookId)
    fun observeChaptersForBook(bookId: String): Flow<List<ChapterEntity>> = dao.observeChaptersForBook(bookId)
    suspend fun getChaptersForBook(bookId: String): List<ChapterEntity> = dao.getChaptersForBook(bookId)

    suspend fun loadReaderBook(
        book: BookEntity,
        language: BookLanguage = BookLanguage.ENGLISH,
    ): LoadedBookContent = withContext(Dispatchers.IO) {
        val dbChapters = if (language == BookLanguage.ENGLISH) dao.getChaptersForBook(book.id) else emptyList()
        BookContentLoader.loadBook(book, dbChapters, context, language)
    }

    suspend fun loadTocForBook(
        book: BookEntity,
        language: BookLanguage = BookLanguage.ENGLISH,
    ): List<AssetTocItem> = withContext(Dispatchers.IO) {
        if (language == BookLanguage.HINGLISH) {
            val hiPath = book.hinglishAssetPath
            return@withContext if (!hiPath.isNullOrBlank()) {
                BookContentLoader.loadAssetToc(context, hiPath)
            } else {
                emptyList()
            }
        }
        val dbChapters = dao.getChaptersForBook(book.id)
        if (dbChapters.isNotEmpty()) {
            return@withContext dbChapters.mapIndexed { idx, ch ->
                AssetTocItem(idx, ch.title, ch.isSubchapter)
            }
        }
        val path = book.assetPath
        if (!path.isNullOrBlank()) {
            return@withContext BookContentLoader.loadAssetToc(context, path)
        }
        emptyList()
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        dao.insertCategories(LumoraSeedData.categories)
        seedOfflineManifest("books_manifest.json")
    }

    /**
     * Seeds all 43 verified, complete bilingual offline books from app/src/main/assets/books_manifest.json.
     * - Idempotent and lossless: preserves reading progress, bookmarks, favourites, and saved library.
     * - Preserves any custom books added by ROZAN inside Admin Book Manager.
     * - Removes legacy metadata-only placeholders and removed untranslated bundled books so the public library has exactly 43 books.
     */
    private suspend fun seedOfflineManifest(manifestAsset: String) {
        val raw = runCatching {
            context.assets.open(manifestAsset).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return

        val array = JSONArray(raw)
        val manifestIds = HashSet<String>(array.length())

        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val bookId = item.getString("id")
            manifestIds.add(bookId)

            val wordCount = item.optInt("wordCount", 0)
            val estPages = (wordCount / 225).coerceAtLeast(1)
            val assetPath = item.getString("assetPath")
            val hinglishAssetPath = item.optString("hinglishAssetPath", "").takeIf { it.isNotBlank() }
            val hasHinglish = hinglishAssetPath != null && runCatching {
                context.assets.open(hinglishAssetPath).use { true }
            }.getOrDefault(false)
            val hinglishWordCount = item.optInt("hinglishWordCount", 0)
            val estHinglishPages = if (hasHinglish) (hinglishWordCount / 225).coerceAtLeast(1) else 0
            val isPd = item.optString("copyrightStatus").contains("Public Domain", ignoreCase = true)

            val existing = dao.getBookById(bookId)
            if (existing == null) {
                dao.upsertBook(
                    BookEntity(
                        id = bookId,
                        categoryId = item.getString("categoryId"),
                        title = item.getString("title"),
                        subtitle = item.optString("subtitle", ""),
                        author = item.getString("author"),
                        description = item.getString("description"),
                        subject = item.optString("subject", "General"),
                        keywords = item.optString("keywords", ""),
                        publicationYear = item.optString("publicationYear", ""),
                        edition = item.optString("edition", ""),
                        language = item.optString("language", "English"),
                        sourceName = item.optString("sourceName", "LUMORA Offline Library"),
                        sourceUrl = item.optString("sourceUrl", ""),
                        licenseName = item.optString("licenseName", ""),
                        licenseSummary = item.optString("licenseSummary", ""),
                        copyrightStatus = item.optString("copyrightStatus", ""),
                        allowOnlineRead = true,
                        allowPdfAccess = false,
                        allowDownload = false,
                        allowRedistribution = true,
                        allowCommercialUse = item.optBoolean("allowCommercialUse", isPd),
                        reviewNote = "",
                        isFeatured = item.optBoolean("isFeatured", false),
                        isPopular = item.optBoolean("isPopular", false),
                        addedOrder = item.optInt("addedOrder", i + 1),
                        isDownloadedOffline = true,
                        totalPages = estPages,
                        isPublished = true,
                        contentSourceType = ContentSourceType.BUNDLED_ASSET.name,
                        attributionText = item.optString("attributionText", ""),
                        rightsVerified = true,
                        hasCompleteContent = true,
                        assetPath = assetPath,
                        hinglishAssetPath = if (hasHinglish) hinglishAssetPath else null,
                        hasCompleteHinglish = hasHinglish,
                        hinglishTotalPages = estHinglishPages,
                    )
                )
            } else if (
                !existing.hasCompleteContent ||
                existing.assetPath != assetPath ||
                existing.licenseName != item.optString("licenseName") ||
                existing.hasCompleteHinglish != hasHinglish ||
                existing.hinglishAssetPath != (if (hasHinglish) hinglishAssetPath else null)
            ) {
                // Upgrade existing catalog row seamlessly while preserving ALL English & Hinglish user progress!
                dao.upsertBook(
                    existing.copy(
                        categoryId = item.getString("categoryId"),
                        title = item.getString("title"),
                        subtitle = item.optString("subtitle", existing.subtitle),
                        author = item.getString("author"),
                        description = item.getString("description"),
                        edition = item.optString("edition", existing.edition),
                        sourceName = item.optString("sourceName", existing.sourceName),
                        sourceUrl = item.optString("sourceUrl", existing.sourceUrl),
                        licenseName = item.optString("licenseName", existing.licenseName),
                        licenseSummary = item.optString("licenseSummary", existing.licenseSummary),
                        copyrightStatus = item.optString("copyrightStatus", existing.copyrightStatus),
                        attributionText = item.optString("attributionText", existing.attributionText),
                        allowDownload = false,
                        allowRedistribution = true,
                        allowCommercialUse = item.optBoolean("allowCommercialUse", isPd),
                        rightsVerified = true,
                        hasCompleteContent = true,
                        isDownloadedOffline = true,
                        isPublished = existing.isPublished,
                        contentSourceType = if (existing.contentSourceType == ContentSourceType.METADATA_ONLY.name) {
                            ContentSourceType.BUNDLED_ASSET.name
                        } else existing.contentSourceType,
                        assetPath = assetPath,
                        hinglishAssetPath = if (hasHinglish) hinglishAssetPath else null,
                        hasCompleteHinglish = hasHinglish,
                        hinglishTotalPages = if (hasHinglish) existing.hinglishTotalPages.coerceAtLeast(estHinglishPages) else 0,
                        totalPages = existing.totalPages.coerceAtLeast(estPages),
                        addedOrder = item.optInt("addedOrder", existing.addedOrder),
                        reviewNote = "",
                    )
                )
            }
        }

        // Remove legacy placeholders and removed untranslated bundled books (never touch admin-added books or IMPORTED_*/ADMIN_CHAPTERS entries)
        if (manifestIds.isNotEmpty()) {
            dao.deleteObsoleteLegacyBooks(manifestIds.toList())
        }
    }

    // ---- Public Reader Operations (No download/export/share exposed to users) ----

    suspend fun toggleSavedInLibrary(book: BookEntity) {
        dao.setSavedInLibrary(book.id, !book.isSavedInLibrary)
    }

    suspend fun toggleFavorite(book: BookEntity) {
        dao.setFavorite(book.id, !book.isFavorite)
    }

    suspend fun updateReadingProgress(
        bookId: String,
        page: Int,
        totalPages: Int,
        chapterIndex: Int,
        language: BookLanguage = BookLanguage.ENGLISH,
        totalChapters: Int = 0,
        navigationMode: ReadingNavigationMode = ReadingNavigationMode.NORMAL_PAGE_SWIPE,
    ) {
        val now = System.currentTimeMillis()
        // Always record independent mode-specific progress
        dao.upsertModeProgress(
            ReadingModeProgressEntity(
                contentType = "BOOK",
                contentId = bookId,
                languageCode = language.name,
                navigationMode = navigationMode.name,
                pageIndex = page.coerceAtLeast(0),
                totalPages = totalPages.coerceAtLeast(0),
                chapterIndex = chapterIndex.coerceAtLeast(0),
                totalChapters = totalChapters.coerceAtLeast(0),
                lastReadAt = now,
            )
        )
        // Preserve existing primary table updates for Home/Library Continue Reading & Normal Page Swipe
        if (navigationMode == ReadingNavigationMode.NORMAL_PAGE_SWIPE) {
            if (language == BookLanguage.HINGLISH) {
                dao.updateHinglishReadingProgress(bookId, page, totalPages, chapterIndex, now)
            } else {
                dao.updateReadingProgress(bookId, page, totalPages, chapterIndex, now)
            }
        }
    }

    suspend fun getModeProgress(
        bookId: String,
        language: BookLanguage,
        navigationMode: ReadingNavigationMode,
    ): ReadingModeProgressEntity? {
        return dao.getModeProgress("BOOK", bookId, language.name, navigationMode.name)
    }

    suspend fun setBookPreferredLanguage(bookId: String, language: BookLanguage) {
        dao.updateBookPreferredLanguage(bookId, language.name)
    }

    suspend fun toggleBookmark(
        bookId: String,
        pageIndex: Int,
        chapterTitle: String,
        snippet: String,
        currentlyBookmarked: Boolean,
        language: BookLanguage = BookLanguage.ENGLISH,
        navigationMode: ReadingNavigationMode = ReadingNavigationMode.NORMAL_PAGE_SWIPE,
    ) {
        if (currentlyBookmarked) {
            dao.deleteBookmarkAtPageForLanguageAndMode(bookId, pageIndex, language.name, navigationMode.name)
        } else {
            dao.insertBookmark(
                BookmarkEntity(
                    bookId = bookId,
                    pageIndex = pageIndex,
                    chapterTitle = chapterTitle,
                    snippet = snippet.take(160).replace("\n", " ").trim(),
                    language = language.name,
                    navigationMode = navigationMode.name,
                )
            )
        }
    }

    suspend fun deleteBookmark(bookmarkId: Long) {
        dao.deleteBookmark(bookmarkId)
    }
}
