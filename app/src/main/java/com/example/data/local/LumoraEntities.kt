package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class IslamicReviewStatus(val label: String, val shortLabel: String) {
    APPROVED("Approved", "Approved"),
    CONDITIONAL("Conditional — Context Noted", "Conditional"),
    REJECTED("Rejected", "Rejected"),
    UNREVIEWED("Pending Scholarly Review", "Pending"),
}

enum class BookLanguage(val label: String, val shortLabel: String) {
    ENGLISH("English", "EN"),
    HINGLISH("Hinglish", "Hinglish"),
}

enum class ReaderThemeMode(val label: String) {
    LIGHT("Light"),
    SEPIA("Cream"),
    DARK("Dark"),
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class BookSortOption(val label: String) {
    TITLE("Title A–Z"),
    AUTHOR("Author A–Z"),
    YEAR_DESC("Newest Edition"),
    YEAR_ASC("Classic First"),
    RECENT("Recently Added"),
}

enum class ContentSourceType(val label: String) {
    METADATA_ONLY("Metadata Only"),
    BUNDLED_ASSET("Bundled Asset"),
    ADMIN_CHAPTERS("Managed Chapters"),
    AUTHORIZED_REMOTE("Authorized Online Source"),
    IMPORTED_EPUB("Imported EPUB"),
    IMPORTED_PDF("Imported PDF"),
    IMPORTED_TXT("Imported Text"),
    IMPORTED_HTML("Imported HTML"),
}

enum class ChapterFormat(val label: String) {
    PLAIN_TEXT("Plain Text"),
    HTML("HTML"),
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val shortDescription: String,
    val iconKey: String,
    val targetBookCount: Int = 10,
    val colorHex: Long,
    val displayOrder: Int,
)

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val title: String,
    val subtitle: String = "",
    val author: String,
    val description: String,
    val subject: String,
    val keywords: String,
    val publicationYear: String,
    val edition: String,
    val language: String = "English",
    val sourceName: String,
    val sourceUrl: String,
    val licenseName: String,
    val licenseSummary: String,
    val copyrightStatus: String,
    val allowOnlineRead: Boolean,
    val allowPdfAccess: Boolean,
    val allowDownload: Boolean,
    val allowRedistribution: Boolean,
    val allowCommercialUse: Boolean,
    val gutenbergId: Int? = null,
    val ratingText: String = "Not fetched offline",
    val ratingSource: String = "External ratings not loaded offline (never fabricated)",
    // Internal research fields — kept strictly separate from public UI
    val reviewStatus: String = IslamicReviewStatus.UNREVIEWED.name,
    val reviewNote: String,
    val reviewerName: String = "Unassigned — Awaiting Review",
    val reviewUpdatedAt: Long = 0L,
    val isFeatured: Boolean = false,
    val isPopular: Boolean = false,
    val addedOrder: Int = 0,
    val isSavedInLibrary: Boolean = false,
    val isFavorite: Boolean = false,
    val isDownloadedOffline: Boolean = false,
    val localFilePath: String? = null,
    val localFileFormat: String? = null, // "TXT", "EPUB", "PDF", "HTML"
    val lastReadPage: Int = 0,
    val totalPages: Int = 1,
    val lastChapterIndex: Int = 0,
    val lastReadAt: Long = 0L,
    val isUserImported: Boolean = false,
    // v2: Complete Book Management & Hybrid Content System
    val coverImagePath: String? = null,
    val isPublished: Boolean = true,
    val contentSourceType: String = ContentSourceType.METADATA_ONLY.name,
    val attributionText: String = "",
    val rightsVerified: Boolean = false,
    val hasCompleteContent: Boolean = false,
    val assetPath: String? = null,
    // v3: Bilingual English + Hinglish support with independent reading progress
    val hinglishAssetPath: String? = null,
    val hasCompleteHinglish: Boolean = false,
    val hinglishTotalPages: Int = 0,
    val lastReadPageHinglish: Int = 0,
    val lastChapterIndexHinglish: Int = 0,
    val lastReadAtHinglish: Long = 0L,
    val preferredLanguage: String = BookLanguage.ENGLISH.name,
) {
    val islamicStatus: IslamicReviewStatus
        get() = runCatching { IslamicReviewStatus.valueOf(reviewStatus) }
            .getOrDefault(IslamicReviewStatus.UNREVIEWED)

    val sourceType: ContentSourceType
        get() = runCatching { ContentSourceType.valueOf(contentSourceType) }
            .getOrDefault(ContentSourceType.METADATA_ONLY)

    val selectedLanguage: BookLanguage
        get() = runCatching { BookLanguage.valueOf(preferredLanguage) }
            .getOrDefault(BookLanguage.ENGLISH)

    val progressFraction: Float
        get() = if (totalPages <= 0) 0f else (lastReadPage.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)

    fun lastPageFor(language: BookLanguage): Int =
        if (language == BookLanguage.HINGLISH) lastReadPageHinglish else lastReadPage

    fun totalPagesFor(language: BookLanguage): Int =
        if (language == BookLanguage.HINGLISH) hinglishTotalPages.coerceAtLeast(1) else totalPages.coerceAtLeast(1)

    fun lastReadAtFor(language: BookLanguage): Long =
        if (language == BookLanguage.HINGLISH) lastReadAtHinglish else lastReadAt

    val latestReadAt: Long
        get() = maxOf(lastReadAt, lastReadAtHinglish)

    val lastActiveLanguage: BookLanguage
        get() = if (lastReadAtHinglish > lastReadAt) BookLanguage.HINGLISH else BookLanguage.ENGLISH
}

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("bookId"), Index("orderIndex")]
)
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val title: String,
    val parentChapterId: Long? = null, // null = top-level chapter, non-null = subchapter
    val orderIndex: Int = 0,
    val contentFormat: String = ChapterFormat.PLAIN_TEXT.name, // "PLAIN_TEXT" or "HTML"
    val body: String,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val format: ChapterFormat
        get() = runCatching { ChapterFormat.valueOf(contentFormat) }
            .getOrDefault(ChapterFormat.PLAIN_TEXT)

    val isSubchapter: Boolean
        get() = parentChapterId != null
}

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val pageIndex: Int,
    val chapterTitle: String,
    val snippet: String,
    val language: String = BookLanguage.ENGLISH.name,
    val navigationMode: String = "NORMAL_PAGE_SWIPE",
    val createdAt: Long = System.currentTimeMillis(),
) {
    val bookLanguage: BookLanguage
        get() = runCatching { BookLanguage.valueOf(language) }
            .getOrDefault(BookLanguage.ENGLISH)
}

/**
 * Independent reading progress stored per (contentType, contentId, languageCode, navigationMode).
 * Preserves existing `books` and `scripture_progress` tables untouched while giving
 * Normal Page Swipe and Whole Chapter / Section Swipe completely independent positions.
 */
@Entity(
    tableName = "reading_mode_progress",
    primaryKeys = ["contentType", "contentId", "languageCode", "navigationMode"],
)
data class ReadingModeProgressEntity(
    val contentType: String, // "BOOK" or "SCRIPTURE"
    val contentId: String,
    val languageCode: String,
    val navigationMode: String, // "NORMAL_PAGE_SWIPE" or "WHOLE_CHAPTER_SWIPE"
    val pageIndex: Int = 0,
    val totalPages: Int = 0,
    val chapterIndex: Int = 0,
    val totalChapters: Int = 0,
    val lastReadAt: Long = 0L,
)

@Entity(tableName = "review_audits")
data class ReviewAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val bookTitle: String,
    val previousStatus: String,
    val newStatus: String,
    val reviewerName: String,
    val note: String,
    val timestamp: Long = System.currentTimeMillis(),
)
