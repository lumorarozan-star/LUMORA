package com.example.data.reader

import com.example.data.religious.ScriptureChapter

enum class ReadingNavigationMode(val label: String, val shortLabel: String) {
    NORMAL_PAGE_SWIPE("Normal Page Swipe", "Page Swipe"),
    WHOLE_CHAPTER_SWIPE("Whole Chapter Swipe", "Chapter Swipe"),
}

data class ChapterGroup(
    val label: String,
    val startChapterIndex: Int,
    val endChapterIndexExclusive: Int,
) {
    val count: Int get() = (endChapterIndexExclusive - startChapterIndex).coerceAtLeast(0)
}

data class ReadingUnitSpec(
    val wholeModeTitle: String,
    val unitSingular: String,
    val unitPlural: String,
    val parentGroupLabel: String? = null,
    val wholeModeSubtitle: String,
    val prevLabel: String,
    val nextLabel: String,
    val browseLabel: String,
    val recensionNote: String? = null,
)

/**
 * Resolves exact traditional terminology and structural groups for every book in LUMORA:
 * - Holy Quran (Surah), Tazkirul Quran & Al-Mukhtasar (Commentary Section / Surah)
 * - Holy Bible (Biblical Chapter / Book of the Bible)
 * - Torah (Chapter / Five Books of Moses)
 * - Bhagavad Gita (Adhyaya)
 * - Four Vedas (each preserving its actual distinct structure & recension)
 * - Dhammapada (Vagga)
 * - All 43 English + 43 Hinglish general books (detecting Chapter / Part / Letter / Book / Lesson / Unit / Section)
 */
object ReadingNavigationResolver {

    private val chapterWordRegex = Regex("^(chapter|ch\\.?|adhyaya)\\b", RegexOption.IGNORE_CASE)
    private val partWordRegex = Regex("(\\bpart\\s+[ivxlcdm0-9]+\\b|^complete text\\s*[—–-]\\s*part\\b)", RegexOption.IGNORE_CASE)
    private val letterWordRegex = Regex("^letter\\s+[ivxlcdm0-9]+\\b", RegexOption.IGNORE_CASE)
    private val bookWordRegex = Regex("^(book|volume)\\s+[ivxlcdm0-9]+\\b", RegexOption.IGNORE_CASE)
    private val lessonWordRegex = Regex("^lesson\\s+[ivxlcdm0-9]+\\b", RegexOption.IGNORE_CASE)
    private val unitWordRegex = Regex("^unit\\s+[ivxlcdm0-9]+\\b", RegexOption.IGNORE_CASE)
    private val numberedSectionRegex = Regex("^\\d+\\.\\d+\\b")

    fun forScripture(
        scriptureId: String,
        languageCode: String = "",
    ): ReadingUnitSpec {
        return when {
            scriptureId == "scripture_quran" -> ReadingUnitSpec(
                wholeModeTitle = "Whole Surah Swipe",
                unitSingular = "Surah",
                unitPlural = "Surahs",
                parentGroupLabel = null,
                wholeModeSubtitle = "One complete Surah per swipe · Ayah navigation preserved",
                prevLabel = "Previous Surah",
                nextLabel = "Next Surah",
                browseLabel = "Browse Surahs",
            )
            scriptureId.startsWith("tazkirul_quran") || scriptureId.startsWith("al_mukhtasar") -> ReadingUnitSpec(
                wholeModeTitle = "Whole Section Swipe",
                unitSingular = "Section",
                unitPlural = "Sections",
                parentGroupLabel = "Surah",
                wholeModeSubtitle = "One commentary section per swipe · Surah & Ayah preserved",
                prevLabel = "Previous Section",
                nextLabel = "Next Section",
                browseLabel = "Browse Sections",
            )
            scriptureId == "scripture_bible" -> ReadingUnitSpec(
                wholeModeTitle = "Whole Chapter Swipe",
                unitSingular = "Chapter",
                unitPlural = "Chapters",
                parentGroupLabel = "Book",
                wholeModeSubtitle = "One Biblical chapter per swipe across all 66 books",
                prevLabel = "Previous Chapter",
                nextLabel = "Next Chapter",
                browseLabel = "Browse Books & Chapters",
            )
            scriptureId == "scripture_torah" -> ReadingUnitSpec(
                wholeModeTitle = "Whole Chapter Swipe",
                unitSingular = "Chapter",
                unitPlural = "Chapters",
                parentGroupLabel = "Book",
                wholeModeSubtitle = "One chapter per swipe across the Five Books of Moses",
                prevLabel = "Previous Chapter",
                nextLabel = "Next Chapter",
                browseLabel = "Browse Torah Books",
            )
            scriptureId == "scripture_gita" -> ReadingUnitSpec(
                wholeModeTitle = "Whole Adhyaya Swipe",
                unitSingular = "Adhyaya",
                unitPlural = "Adhyayas",
                parentGroupLabel = null,
                wholeModeSubtitle = "One complete Adhyaya per swipe · Verse navigation preserved",
                prevLabel = "Previous Adhyaya",
                nextLabel = "Next Adhyaya",
                browseLabel = "Browse Adhyayas",
            )
            scriptureId == "scripture_rigveda" -> ReadingUnitSpec(
                wholeModeTitle = "Whole Sukta Swipe",
                unitSingular = "Sukta",
                unitPlural = "Suktas",
                parentGroupLabel = "Mandala",
                wholeModeSubtitle = "Mandala & Sukta navigation · One complete Sukta per swipe",
                prevLabel = "Previous Sukta",
                nextLabel = "Next Sukta",
                browseLabel = "Browse Mandalas & Suktas",
            )
            scriptureId == "scripture_samaveda" && languageCode == "sa" -> ReadingUnitSpec(
                wholeModeTitle = "Whole Prapathaka Swipe",
                unitSingular = "Prapathaka",
                unitPlural = "Prapathakas",
                parentGroupLabel = "Archika",
                wholeModeSubtitle = "Purvarchika & Uttararchika · One complete Prapathaka per swipe",
                prevLabel = "Previous Prapathaka",
                nextLabel = "Next Prapathaka",
                browseLabel = "Browse Prapathakas",
            )
            scriptureId == "scripture_samaveda" -> ReadingUnitSpec(
                wholeModeTitle = "Whole Hymn Section Swipe",
                unitSingular = "Section",
                unitPlural = "Sections",
                parentGroupLabel = "Book",
                wholeModeSubtitle = "Preserves Samaveda Part, Book & Chapter hymn structure",
                prevLabel = "Previous Section",
                nextLabel = "Next Section",
                browseLabel = "Browse Sections",
            )
            scriptureId == "scripture_yajurveda" -> ReadingUnitSpec(
                wholeModeTitle = "Whole Adhyaya Swipe",
                unitSingular = "Adhyaya",
                unitPlural = "Adhyayas",
                parentGroupLabel = null,
                wholeModeSubtitle = "Shukla Yajurveda (Vajasaneyi) · One Adhyaya per swipe",
                prevLabel = "Previous Adhyaya",
                nextLabel = "Next Adhyaya",
                browseLabel = "Browse Adhyayas",
                recensionNote = "Shukla Yajurveda (40 Adhyayas)",
            )
            scriptureId == "scripture_atharvaveda" -> ReadingUnitSpec(
                wholeModeTitle = "Whole Sukta Swipe",
                unitSingular = "Sukta",
                unitPlural = "Suktas",
                parentGroupLabel = "Kanda",
                wholeModeSubtitle = "Kanda & Sukta navigation · One complete Sukta per swipe",
                prevLabel = "Previous Sukta",
                nextLabel = "Next Sukta",
                browseLabel = "Browse Kandas & Suktas",
            )
            scriptureId == "scripture_dhammapada" -> ReadingUnitSpec(
                wholeModeTitle = "Whole Vagga Swipe",
                unitSingular = "Vagga",
                unitPlural = "Vaggas",
                parentGroupLabel = null,
                wholeModeSubtitle = "One complete Vagga per swipe · Verse navigation preserved",
                prevLabel = "Previous Vagga",
                nextLabel = "Next Vagga",
                browseLabel = "Browse Vaggas",
            )
            else -> ReadingUnitSpec(
                wholeModeTitle = "Whole Chapter / Section Swipe",
                unitSingular = "Section",
                unitPlural = "Sections",
                parentGroupLabel = null,
                wholeModeSubtitle = "One complete chapter or section per swipe",
                prevLabel = "Previous Section",
                nextLabel = "Next Section",
                browseLabel = "Browse Sections",
            )
        }
    }

    fun forGeneralBook(chapters: List<ReaderChapter>): ReadingUnitSpec {
        if (chapters.isEmpty()) {
            return ReadingUnitSpec(
                wholeModeTitle = "Whole Chapter Swipe",
                unitSingular = "Chapter",
                unitPlural = "Chapters",
                wholeModeSubtitle = "One complete chapter or section per swipe",
                prevLabel = "Previous Chapter",
                nextLabel = "Next Chapter",
                browseLabel = "Browse Chapters",
            )
        }
        val titles = chapters.map { it.title.trim() }.filter { it.isNotEmpty() }
        val nonMetaTitles = titles.filterNot {
            val l = it.lowercase()
            l == "introduction" || l == "preface" || l.startsWith("preface") || l == "chapter page" || l == "complete text"
        }.ifEmpty { titles }
        val total = nonMetaTitles.size.coerceAtLeast(1)
        val hasSubchapters = chapters.any { it.isSubchapter }

        val chapterHits = nonMetaTitles.count { chapterWordRegex.containsMatchIn(it) }
        val partHits = nonMetaTitles.count { partWordRegex.containsMatchIn(it) }
        val letterHits = nonMetaTitles.count { letterWordRegex.containsMatchIn(it) }
        val bookHits = nonMetaTitles.count { bookWordRegex.containsMatchIn(it) }
        val lessonHits = nonMetaTitles.count { lessonWordRegex.containsMatchIn(it) }
        val unitHits = nonMetaTitles.count { unitWordRegex.containsMatchIn(it) }
        val numberedHits = nonMetaTitles.count { numberedSectionRegex.containsMatchIn(it) }

        val (singular, plural, modeTitle, parentLabel) = when {
            chapterHits >= (total * 0.4f).coerceAtLeast(2f) || (total <= 5 && chapterHits >= 1) ->
                Quad("Chapter", "Chapters", "Whole Chapter Swipe", if (hasSubchapters) "Chapter" else null)
            letterHits >= (total * 0.5f).coerceAtLeast(2f) ->
                Quad("Letter", "Letters", "Whole Letter Swipe", null)
            partHits >= (total * 0.5f).coerceAtLeast(2f) ->
                Quad("Part", "Parts", "Whole Part Swipe", null)
            lessonHits >= (total * 0.4f).coerceAtLeast(2f) ->
                Quad("Lesson", "Lessons", "Whole Lesson Swipe", if (hasSubchapters) "Unit" else null)
            unitHits >= (total * 0.4f).coerceAtLeast(2f) ->
                Quad("Unit", "Units", "Whole Unit Swipe", null)
            bookHits >= (total * 0.35f).coerceAtLeast(2f) && !hasSubchapters ->
                Quad("Book", "Books", "Whole Book Section Swipe", null)
            numberedHits >= (total * 0.4f).coerceAtLeast(2f) ->
                Quad("Section", "Sections", "Whole Section Swipe", if (hasSubchapters) "Chapter" else null)
            hasSubchapters ->
                Quad("Section", "Sections", "Whole Chapter / Section Swipe", "Chapter")
            else ->
                Quad("Section", "Sections", "Whole Section Swipe", null)
        }

        return ReadingUnitSpec(
            wholeModeTitle = modeTitle,
            unitSingular = singular,
            unitPlural = plural,
            parentGroupLabel = parentLabel,
            wholeModeSubtitle = "One complete ${singular.lowercase()} per swipe",
            prevLabel = "Previous $singular",
            nextLabel = "Next $singular",
            browseLabel = "Browse $plural",
        )
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    /**
     * Extracts natural top-level structural groups for scriptures that use `isSubchapter == false`
     * to mark major boundaries: Bible (66 Books), Torah (5 Books), Rigveda (10 Mandalas),
     * Atharvaveda (20 Kandas), Samaveda SA (2 Archikas), Samaveda EN (15 Books), Tafsir (Surahs).
     */
    fun extractScriptureGroups(
        scriptureId: String,
        languageCode: String,
        chapters: List<ScriptureChapter>,
    ): List<ChapterGroup> {
        if (chapters.isEmpty()) return emptyList()
        val topIndices = chapters.mapIndexedNotNull { idx, ch ->
            if (!ch.isSubchapter) idx else null
        }
        // Only expose groups when there is a real hierarchy (some subchapters exist)
        if (topIndices.size < 2 || topIndices.size == chapters.size) return emptyList()

        return topIndices.mapIndexed { pos, startIdx ->
            val endIdx = topIndices.getOrElse(pos + 1) { chapters.size }
            val rawTitle = chapters[startIdx].title
            val label = cleanScriptureGroupLabel(scriptureId, languageCode, rawTitle)
            ChapterGroup(label = label, startChapterIndex = startIdx, endChapterIndexExclusive = endIdx)
        }
    }

    private fun cleanScriptureGroupLabel(
        scriptureId: String,
        languageCode: String,
        rawTitle: String,
    ): String {
        val t = rawTitle.trim()
        return when {
            scriptureId == "scripture_torah" || scriptureId == "scripture_bible" -> {
                // e.g. "Genesis 1" -> "Genesis"
                // "Bereshit (בראשית) — Genesis 1" -> "Bereshit · Genesis"
                // "उत्पत्ति (Genesis) 1" -> "उत्पत्ति (Genesis)"
                // "Genesis 1 (Bereshit (בראשית))" -> "Genesis"
                // "1 Samuel 1" -> "1 Samuel"
                val beforeParen = t.substringBefore(" (").trim()
                when {
                    t.contains(" — ") -> {
                        val parts = t.split(" — ")
                        val first = parts[0].substringBefore(" (").trim()
                        val second = parts.getOrNull(1).orEmpty().replace(Regex("\\s+\\d+$"), "").trim()
                        if (second.isNotEmpty()) "$first ($second)" else first
                    }
                    else -> {
                        val stripped = t.replace(Regex("\\s+\\d+\\s*(\\(.*)?$"), "").trim()
                        if (stripped.isNotEmpty()) stripped else beforeParen.ifEmpty { t }
                    }
                }
            }
            scriptureId == "scripture_rigveda" || scriptureId == "scripture_atharvaveda" -> {
                // e.g. "Mandala 1 · Hymn 1 (1.1)" -> "Mandala 1"
                // "मण्डल 1 · सूक्त 1 (Mandala 1.1)" -> "मण्डल 1"
                // "काण्ड 1 · सूक्त 1 (Kanda 1.1)" -> "काण्ड 1"
                t.substringBefore(" ·").trim().ifEmpty { t }
            }
            scriptureId == "scripture_samaveda" && languageCode == "sa" -> {
                // e.g. "पूर्वार्चिक (छन्दः) · प्रपाठक 1 (Purvarchika 1)" -> "पूर्वार्चिक (Purvarchika)"
                val base = t.substringBefore(" ·").trim()
                if (t.contains("Purvarchika", ignoreCase = true)) "$base" else base.ifEmpty { t }
            }
            scriptureId == "scripture_samaveda" -> {
                // e.g. "Part I · Book I · Chapter I" -> "Part I · Book I"
                val parts = t.split(" · ")
                if (parts.size >= 2) "${parts[0]} · ${parts[1]}" else t
            }
            scriptureId.startsWith("tazkirul_quran") || scriptureId.startsWith("al_mukhtasar") -> {
                // e.g. "Surah 1. Al-Fatihah (अल-फ़ातिहा) — Ayah 1" -> "Surah 1. Al-Fatihah (अल-फ़ातिहा)"
                t.substringBefore(" — ").trim().ifEmpty { t }
            }
            else -> t
        }
    }

    /**
     * Extracts top-level groups for general books that use `isSubchapter == true` (e.g., OpenStax textbooks).
     */
    fun extractBookGroups(chapters: List<ReaderChapter>): List<ChapterGroup> {
        if (chapters.isEmpty()) return emptyList()
        val topIndices = chapters.mapIndexedNotNull { idx, ch ->
            if (!ch.isSubchapter) idx else null
        }
        if (topIndices.size < 2 || topIndices.size == chapters.size) return emptyList()
        return topIndices.mapIndexed { pos, startIdx ->
            val endIdx = topIndices.getOrElse(pos + 1) { chapters.size }
            ChapterGroup(
                label = chapters[startIdx].title.trim().ifEmpty { "Chapter ${pos + 1}" },
                startChapterIndex = startIdx,
                endChapterIndexExclusive = endIdx,
            )
        }
    }

    fun groupForChapter(groups: List<ChapterGroup>, chapterIndex: Int): ChapterGroup? {
        if (groups.isEmpty()) return null
        return groups.lastOrNull { chapterIndex >= it.startChapterIndex && chapterIndex < it.endChapterIndexExclusive }
            ?: groups.firstOrNull()
    }

    fun chapterPageRange(
        chapterIndex: Int,
        chapterStartPages: List<Int>,
        totalPages: Int,
    ): IntRange {
        if (chapterStartPages.isEmpty() || totalPages <= 0) return 0 until 0
        val safeIdx = chapterIndex.coerceIn(0, chapterStartPages.lastIndex)
        val start = chapterStartPages[safeIdx].coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        val endExclusive = chapterStartPages.getOrElse(safeIdx + 1) { totalPages }
            .coerceIn(start + 1, totalPages)
        return start until endExclusive
    }

    fun chapterIndexForPage(pageIndex: Int, chapterStartPages: List<Int>): Int {
        if (chapterStartPages.isEmpty()) return 0
        var low = 0
        var high = chapterStartPages.lastIndex
        var result = 0
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (chapterStartPages[mid] <= pageIndex) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }

    /**
     * Resolves target page when switching from WHOLE_CHAPTER_SWIPE back to NORMAL_PAGE_SWIPE:
     * - If the user is still on the same chapter as their saved normal-mode page, keep that exact page.
     * - If they moved to a different chapter in whole-chapter mode, jump to that chapter's start page.
     */
    fun resolvePageOnSwitchToNormalMode(
        currentChapterIndex: Int,
        savedNormalPage: Int,
        chapterStartPages: List<Int>,
        totalPages: Int,
    ): Int {
        if (totalPages <= 0 || chapterStartPages.isEmpty()) return 0
        val safeChapter = currentChapterIndex.coerceIn(0, chapterStartPages.lastIndex)
        val clampedSaved = savedNormalPage.coerceIn(0, totalPages - 1)
        val savedChapter = chapterIndexForPage(clampedSaved, chapterStartPages)
        return if (savedChapter == safeChapter) {
            clampedSaved
        } else {
            chapterStartPages[safeChapter].coerceIn(0, totalPages - 1)
        }
    }
}
