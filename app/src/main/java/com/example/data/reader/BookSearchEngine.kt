package com.example.data.reader

import com.example.data.local.BookLanguage

enum class BookSearchHitKind {
    CHAPTER,
    SECTION,
    PASSAGE,
}

data class BookSearchHit(
    val kind: BookSearchHitKind,
    val chapterIndex: Int,
    val chapterTitle: String,
    val pageIndex: Int,
    val snippet: String,
    val matchTerm: String,
)

internal data class IndexedChapter(
    val chapter: ReaderChapter,
    val normalizedTitle: String,
    val detectedNumber: Int?,
)

internal data class IndexedPage(
    val pageIndex: Int,
    val chapterIndex: Int,
    val chapterTitle: String,
    val text: String,
    val lowercaseText: String,
)

/**
 * Lightweight, cached, language-isolated offline search index built once per
 * loaded book edition (`LoadedBookContent`). Never rebuilds on keystrokes.
 */
class BookSearchIndex internal constructor(
    val bookKey: String,
    val language: BookLanguage,
    private val chapters: List<IndexedChapter>,
    private val pages: List<IndexedPage>,
) {
    fun search(rawQuery: String, maxChapterHits: Int = 50, maxPassageHits: Int = 60): List<BookSearchHit> {
        val q = rawQuery.trim()
        if (q.isEmpty()) return emptyList()
        val lower = q.lowercase()
        val compact = compactToken(lower)

        val chapterNumberQuery = extractChapterNumberQuery(lower)
        val chapterHits = ArrayList<BookSearchHit>()
        val matchedChapterKeys = HashSet<Int>()

        // 1. Exact or prefix chapter number / title / section heading matches
        for (item in chapters) {
            val ch = item.chapter
            val numberMatch = chapterNumberQuery != null && (
                item.detectedNumber == chapterNumberQuery ||
                    (item.detectedNumber == null && ch.index + 1 == chapterNumberQuery)
                )
            val titleContains = item.normalizedTitle.contains(lower) ||
                (compact.isNotEmpty() && compactToken(item.normalizedTitle).contains(compact))
            // Also support "Chapter 5" matching ordinal chapter 5 when titles don't literally say "Chapter 5"
            val ordinalFallback = chapterNumberQuery != null &&
                !ch.isSubchapter &&
                item.detectedNumber == null &&
                ch.index + 1 == chapterNumberQuery

            if (numberMatch || titleContains || ordinalFallback) {
                matchedChapterKeys.add(ch.index)
                chapterHits.add(
                    BookSearchHit(
                        kind = if (ch.isSubchapter) BookSearchHitKind.SECTION else BookSearchHitKind.CHAPTER,
                        chapterIndex = ch.index,
                        chapterTitle = ch.title,
                        pageIndex = ch.startPageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)),
                        snippet = if (ch.isSubchapter) "Section · Page ${ch.startPageIndex + 1}" else "Chapter · Page ${ch.startPageIndex + 1}",
                        matchTerm = q,
                    )
                )
                if (chapterHits.size >= maxChapterHits) break
            }
        }

        // If query is just a bare 1–3 digit number and no literal match was found, jump by ordinal position
        if (chapterHits.isEmpty() && chapterNumberQuery != null) {
            val mainChapters = chapters.filter { !it.chapter.isSubchapter }
            val byOrdinal = mainChapters.getOrNull(chapterNumberQuery - 1)
                ?: chapters.getOrNull(chapterNumberQuery - 1)
            if (byOrdinal != null) {
                val ch = byOrdinal.chapter
                chapterHits.add(
                    BookSearchHit(
                        kind = if (ch.isSubchapter) BookSearchHitKind.SECTION else BookSearchHitKind.CHAPTER,
                        chapterIndex = ch.index,
                        chapterTitle = ch.title,
                        pageIndex = ch.startPageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)),
                        snippet = "Page ${ch.startPageIndex + 1}",
                        matchTerm = q,
                    )
                )
            }
        }

        // 2. Full-text word/phrase search across ALL pages and ALL chapters of this edition
        val passageHits = ArrayList<BookSearchHit>()
        if (lower.length >= 2) {
            val words = lower.split(Regex("\\s+")).filter { it.length >= 2 }
            for (page in pages) {
                val exactIdx = page.lowercaseText.indexOf(lower)
                val matchIdx = if (exactIdx >= 0) {
                    exactIdx
                } else if (words.size >= 2 && words.all { page.lowercaseText.contains(it) }) {
                    page.lowercaseText.indexOf(words.first())
                } else {
                    -1
                }
                if (matchIdx >= 0) {
                    val start = (matchIdx - 48).coerceAtLeast(0)
                    val end = (matchIdx + q.length + 88).coerceAtMost(page.text.length)
                    val prefix = if (start > 0) "…" else ""
                    val suffix = if (end < page.text.length) "…" else ""
                    val snippet = prefix + page.text.substring(start, end)
                        .replace('\n', ' ')
                        .replace(Regex("\\s+"), " ")
                        .trim() + suffix
                    passageHits.add(
                        BookSearchHit(
                            kind = BookSearchHitKind.PASSAGE,
                            chapterIndex = page.chapterIndex,
                            chapterTitle = page.chapterTitle,
                            pageIndex = page.pageIndex,
                            snippet = snippet,
                            matchTerm = q,
                        )
                    )
                    if (passageHits.size >= maxPassageHits) break
                }
            }
        }

        return chapterHits + passageHits
    }

    /** Returns up to [limit] top-level chapters as instant suggestions when the search bar is empty. */
    fun chapterSuggestions(limit: Int = 25): List<BookSearchHit> =
        chapters.take(limit).map { item ->
            val ch = item.chapter
            BookSearchHit(
                kind = if (ch.isSubchapter) BookSearchHitKind.SECTION else BookSearchHitKind.CHAPTER,
                chapterIndex = ch.index,
                chapterTitle = ch.title,
                pageIndex = ch.startPageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)),
                snippet = "Page ${ch.startPageIndex + 1}",
                matchTerm = "",
            )
        }

    companion object {
        private val CHAPTER_QUERY_REGEX = Regex(
            "^(?:chapter|chap|ch|adhyaya|adhayay|paath|path|part|section|sec|book|lesson|unit|module)?\\s*\\.?\\s*(\\d{1,4})$"
        )
        private val CHAPTER_TITLE_NUM_REGEX = Regex(
            "(?:chapter|chap|ch\\.?|adhyaya|part|section|book|module|unit|lesson|^)\\s*(\\d{1,4})(?=\\b|[:.\\-–—])",
            RegexOption.IGNORE_CASE
        )
        private val ROMAN_CHAPTER_REGEX = Regex(
            "\\b(chapter|part|book|section)\\s+([ivxlcdm]+)\\b",
            RegexOption.IGNORE_CASE
        )

        fun build(bookKey: String, content: LoadedBookContent): BookSearchIndex {
            val chapterStarts = content.chapters
            val indexedChapters = chapterStarts.map { ch ->
                val detected = detectChapterNumber(ch.title)
                IndexedChapter(
                    chapter = ch,
                    normalizedTitle = ch.title.lowercase(),
                    detectedNumber = detected,
                )
            }
            val indexedPages = ArrayList<IndexedPage>(content.pages.size)
            var currentChapterIdx = 0
            for (pageIdx in content.pages.indices) {
                while (currentChapterIdx + 1 < chapterStarts.size &&
                    chapterStarts[currentChapterIdx + 1].startPageIndex <= pageIdx
                ) {
                    currentChapterIdx++
                }
                val p = content.pages[pageIdx]
                indexedPages.add(
                    IndexedPage(
                        pageIndex = pageIdx,
                        chapterIndex = chapterStarts.getOrNull(currentChapterIdx)?.index ?: 0,
                        chapterTitle = p.chapterTitle.ifBlank {
                            chapterStarts.getOrNull(currentChapterIdx)?.title.orEmpty()
                        },
                        text = p.text,
                        lowercaseText = p.text.lowercase(),
                    )
                )
            }
            return BookSearchIndex(
                bookKey = bookKey,
                language = content.language,
                chapters = indexedChapters,
                pages = indexedPages,
            )
        }

        private fun extractChapterNumberQuery(lower: String): Int? =
            CHAPTER_QUERY_REGEX.matchEntire(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()

        private fun detectChapterNumber(title: String): Int? {
            val m = CHAPTER_TITLE_NUM_REGEX.find(title.trim())
            if (m != null) {
                m.groupValues.getOrNull(1)?.toIntOrNull()?.let { return it }
            }
            val rm = ROMAN_CHAPTER_REGEX.find(title.trim())
            if (rm != null) {
                romanToInt(rm.groupValues[2])?.let { return it }
            }
            return null
        }

        private fun romanToInt(raw: String): Int? {
            val s = raw.uppercase()
            if (s.isEmpty()) return null
            val values = mapOf('I' to 1, 'V' to 5, 'X' to 10, 'L' to 50, 'C' to 100, 'D' to 500, 'M' to 1000)
            var total = 0
            var prev = 0
            for (i in s.length - 1 downTo 0) {
                val cur = values[s[i]] ?: return null
                total += if (cur < prev) -cur else cur
                prev = cur
            }
            return total.takeIf { it > 0 }
        }

        private fun compactToken(s: String): String =
            s.replace(Regex("[\\s\\-_.:,;'\"()]+"), "")
    }
}

/**
 * Tiny bounded LRU cache so reopening or typing inside a book never rebuilds
 * the search index and memory remains friendly on lower-end Android devices.
 */
object BookSearchCache {
    private val cache = object : LinkedHashMap<String, BookSearchIndex>(3, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BookSearchIndex>?): Boolean {
            return size > 3
        }
    }

    fun getOrBuild(bookId: String, content: LoadedBookContent): BookSearchIndex {
        val key = "$bookId::${content.language.name}::${content.pages.size}::${content.chapters.size}"
        synchronized(cache) {
            cache[key]?.let { return it }
        }
        val built = BookSearchIndex.build(key, content)
        synchronized(cache) {
            cache[key] = built
        }
        return built
    }

    fun clear() {
        synchronized(cache) { cache.clear() }
    }
}
