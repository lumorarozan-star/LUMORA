package com.example.data.religious

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

data class ScriptureEdition(
    val languageCode: String,
    val displayLabel: String,
    val shortLabel: String,
    val editionTitle: String,
    val available: Boolean,
    val isRtl: Boolean,
    val isOriginal: Boolean,
    val translatorOrEditor: String,
    val licenseName: String,
    val attribution: String,
    val sourceUrl: String,
    val unavailableReason: String,
    val assetPath: String,
    val sizeBytes: Long,
    val sha256: String,
    val chapterCount: Int,
    val verseCount: Int,
)

data class ReligiousCategory(
    val religionId: String,
    val name: String,
    val subtitle: String,
    val scriptureId: String,
    val scriptureTitle: String,
    val originalTitle: String,
    val originalLanguageLabel: String,
    val coverDrawable: String,
    val accentColorHex: String,
    val secondaryColorHex: String,
    val summary: String,
    val editions: List<ScriptureEdition>,
) {
    val availableEditions: List<ScriptureEdition>
        get() = editions.filter { it.available }

    val originalEdition: ScriptureEdition?
        get() = editions.firstOrNull { it.isOriginal && it.available }
            ?: editions.firstOrNull { it.available }

    fun editionFor(languageCode: String?): ScriptureEdition? {
        if (languageCode != null) {
            editions.firstOrNull { it.languageCode == languageCode && it.available }?.let { return it }
        }
        return originalEdition
    }
}

data class ReligiousManifest(
    val schemaVersion: Int,
    val totalAssetBytes: Long,
    val categories: List<ReligiousCategory>,
    val companionBooks: List<CompanionBook> = emptyList(),
    val additionalScriptures: List<ReligiousCategory> = emptyList(),
)

data class SurahMetadata(
    val number: Int,
    val nameEn: String,
    val nameAr: String,
    val nameHi: String,
    val nameUr: String,
    val ayahCount: Int,
    val revelation: String,
    val aliases: String,
)

data class QuranSearchResult(
    val surah: SurahMetadata,
    val targetAyah: Int? = null,
)

data class CompanionVolume(
    val volumeNumber: Int,
    val title: String,
    val arabicTitle: String,
    val surahStart: Int,
    val surahEnd: Int,
    val sectionCount: Int,
    val assetPath: String,
    val sizeBytes: Long,
    val sha256: String,
)

data class CompanionEdition(
    val languageCode: String,
    val displayLabel: String,
    val shortLabel: String,
    val editionTitle: String,
    val indexAssetPath: String = "",
    val available: Boolean,
    val isRtl: Boolean,
    val isOriginal: Boolean,
    val translatorOrEditor: String,
    val licenseName: String,
    val attribution: String,
    val sourceUrl: String,
    val unavailableReason: String,
    val volumeCount: Int,
    val sectionCount: Int,
    val sizeBytes: Long,
    val volumes: List<CompanionVolume>,
)

data class CompanionBook(
    val religionId: String,
    val bookId: String,
    val title: String,
    val arabicTitle: String,
    val author: String,
    val description: String,
    val indexAssetPath: String,
    val editions: List<CompanionEdition>,
) {
    val availableEditions: List<CompanionEdition>
        get() = editions.filter { it.available }

    val availableEdition: CompanionEdition?
        get() = editions.firstOrNull { it.available }

    fun editionFor(languageCode: String?): CompanionEdition? {
        if (languageCode != null) {
            editions.firstOrNull { it.languageCode == languageCode && it.available }?.let { return it }
        }
        return availableEdition
    }
}

data class TafsirLookupResult(
    val volumeNumber: Int,
    val chapterIndex: Int,
    val surah: Int,
    val startAyah: Int,
    val endAyah: Int,
)

data class ScriptureChapter(
    val index: Int,
    val title: String,
    val isSubchapter: Boolean,
    val isRtl: Boolean,
    val body: String,
)

data class ScripturePage(
    val pageIndex: Int,
    val chapterIndex: Int,
    val chapterTitle: String,
    val isChapterStart: Boolean,
    val isRtl: Boolean,
    val text: String,
)

data class LoadedScriptureContent(
    val scriptureId: String,
    val languageCode: String,
    val title: String,
    val author: String,
    val licenseName: String,
    val attributionText: String,
    val sourceUrl: String,
    val verseCount: Int,
    val chapters: List<ScriptureChapter>,
    val pages: List<ScripturePage>,
    val chapterStartPages: List<Int>,
)

data class ScriptureSearchHit(
    val chapterIndex: Int,
    val chapterTitle: String,
    val pageIndex: Int,
    val snippet: String,
    val isRtl: Boolean,
)

/**
 * Independent reading progress per (scriptureId, languageCode).
 * Stored in its own table so existing general-library books remain untouched.
 */
@Entity(
    tableName = "scripture_progress",
    primaryKeys = ["scriptureId", "languageCode"],
)
data class ScriptureProgressEntity(
    val scriptureId: String,
    val languageCode: String,
    val lastPage: Int = 0,
    val totalPages: Int = 0,
    val lastChapterIndex: Int = 0,
    val lastReadAt: Long = 0L,
)

/**
 * Independent bookmarks per (scriptureId, languageCode).
 */
@Entity(
    tableName = "scripture_bookmarks",
    indices = [
        Index(value = ["scriptureId", "languageCode"]),
    ],
)
data class ScriptureBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val scriptureId: String,
    val languageCode: String,
    val pageIndex: Int,
    val chapterIndex: Int,
    val chapterTitle: String,
    val snippet: String,
    val navigationMode: String = "NORMAL_PAGE_SWIPE",
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Per-scripture saved/favorite/preferred-edition metadata.
 */
@Entity(tableName = "scripture_preferences")
data class ScripturePreferenceEntity(
    @PrimaryKey val scriptureId: String,
    val isSavedInLibrary: Boolean = false,
    val isFavorite: Boolean = false,
    val preferredLanguageCode: String = "",
)
