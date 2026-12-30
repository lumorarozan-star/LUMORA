package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LumoraDao {

    // Categories
    @Query("SELECT * FROM categories ORDER BY displayOrder ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    // Books
    @Query("SELECT * FROM books ORDER BY addedOrder ASC")
    fun observeAllBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId")
    fun observeBook(bookId: String): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getBookById(bookId: String): BookEntity?

    @Query("SELECT COUNT(*) FROM books")
    suspend fun getBookCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBooksIgnore(books: List<BookEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBook(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBookById(bookId: String)

    @Query("DELETE FROM books WHERE id NOT IN (:manifestIds) AND isUserImported = 0 AND (contentSourceType IN ('METADATA_ONLY', 'BUNDLED_ASSET') OR id = 'asset_bacon_of_studies')")
    suspend fun deleteObsoleteLegacyBooks(manifestIds: List<String>)

    @Query("UPDATE books SET isPublished = :published WHERE id = :bookId")
    suspend fun setBookPublished(bookId: String, published: Boolean)

    @Query("UPDATE books SET isSavedInLibrary = :saved WHERE id = :bookId")
    suspend fun setSavedInLibrary(bookId: String, saved: Boolean)

    @Query("UPDATE books SET isFavorite = :favorite, isSavedInLibrary = CASE WHEN :favorite = 1 THEN 1 ELSE isSavedInLibrary END WHERE id = :bookId")
    suspend fun setFavorite(bookId: String, favorite: Boolean)

    @Query("UPDATE books SET lastReadPage = :page, totalPages = :totalPages, lastChapterIndex = :chapterIndex, lastReadAt = :readAt WHERE id = :bookId")
    suspend fun updateReadingProgress(
        bookId: String,
        page: Int,
        totalPages: Int,
        chapterIndex: Int,
        readAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE books SET lastReadPageHinglish = :page, hinglishTotalPages = :totalPages, lastChapterIndexHinglish = :chapterIndex, lastReadAtHinglish = :readAt WHERE id = :bookId")
    suspend fun updateHinglishReadingProgress(
        bookId: String,
        page: Int,
        totalPages: Int,
        chapterIndex: Int,
        readAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE books SET preferredLanguage = :language WHERE id = :bookId")
    suspend fun updateBookPreferredLanguage(bookId: String, language: String)

    @Query("UPDATE books SET isDownloadedOffline = :downloaded, localFilePath = :path, localFileFormat = :format, contentSourceType = :sourceType, hasCompleteContent = :hasContent WHERE id = :bookId")
    suspend fun updateContentAttachment(
        bookId: String,
        downloaded: Boolean,
        path: String?,
        format: String?,
        sourceType: String,
        hasContent: Boolean,
    )

    @Query("UPDATE books SET hasCompleteContent = :hasContent, contentSourceType = :sourceType WHERE id = :bookId")
    suspend fun updateContentStatus(bookId: String, hasContent: Boolean, sourceType: String)

    @Query("UPDATE books SET coverImagePath = :coverPath WHERE id = :bookId")
    suspend fun updateCoverImage(bookId: String, coverPath: String?)

    @Query("UPDATE books SET reviewStatus = :status, reviewNote = :note, reviewerName = :reviewer, reviewUpdatedAt = :updatedAt WHERE id = :bookId")
    suspend fun updateIslamicReview(
        bookId: String,
        status: String,
        note: String,
        reviewer: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    // Chapters & Subchapters
    @Query("SELECT * FROM chapters ORDER BY bookId ASC, orderIndex ASC, id ASC")
    fun observeAllChapters(): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY orderIndex ASC, id ASC")
    fun observeChaptersForBook(bookId: String): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY orderIndex ASC, id ASC")
    suspend fun getChaptersForBook(bookId: String): List<ChapterEntity>

    @Query("SELECT COUNT(*) FROM chapters WHERE bookId = :bookId")
    suspend fun getChapterCountForBook(bookId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapter(chapter: ChapterEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<ChapterEntity>)

    @Query("DELETE FROM chapters WHERE id = :chapterId")
    suspend fun deleteChapterById(chapterId: Long)

    @Query("DELETE FROM chapters WHERE bookId = :bookId")
    suspend fun deleteChaptersForBook(bookId: String)

    @Query("UPDATE chapters SET orderIndex = :orderIndex WHERE id = :chapterId")
    suspend fun updateChapterOrder(chapterId: Long, orderIndex: Int)

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId ORDER BY pageIndex ASC")
    fun observeBookmarksForBook(bookId: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :bookmarkId")
    suspend fun deleteBookmark(bookmarkId: Long)

    @Query("DELETE FROM bookmarks WHERE bookId = :bookId AND pageIndex = :pageIndex")
    suspend fun deleteBookmarkAtPage(bookId: String, pageIndex: Int)

    @Query("DELETE FROM bookmarks WHERE bookId = :bookId AND pageIndex = :pageIndex AND language = :language")
    suspend fun deleteBookmarkAtPageForLanguage(bookId: String, pageIndex: Int, language: String)

    @Query("DELETE FROM bookmarks WHERE bookId = :bookId AND pageIndex = :pageIndex AND language = :language AND navigationMode = :navigationMode")
    suspend fun deleteBookmarkAtPageForLanguageAndMode(
        bookId: String,
        pageIndex: Int,
        language: String,
        navigationMode: String,
    )

    // Independent per-mode reading progress (Normal Page Swipe vs Whole Chapter Swipe)
    @Query("SELECT * FROM reading_mode_progress ORDER BY lastReadAt DESC")
    fun observeAllModeProgress(): Flow<List<ReadingModeProgressEntity>>

    @Query(
        "SELECT * FROM reading_mode_progress " +
            "WHERE contentType = :contentType AND contentId = :contentId " +
            "AND languageCode = :languageCode AND navigationMode = :navigationMode LIMIT 1"
    )
    suspend fun getModeProgress(
        contentType: String,
        contentId: String,
        languageCode: String,
        navigationMode: String,
    ): ReadingModeProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModeProgress(progress: ReadingModeProgressEntity)

    // Review Audits (internal)
    @Query("SELECT * FROM review_audits ORDER BY timestamp DESC")
    fun observeReviewAudits(): Flow<List<ReviewAuditEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewAudit(audit: ReviewAuditEntity)
}
