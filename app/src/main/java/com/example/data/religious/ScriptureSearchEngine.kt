package com.example.data.religious

import java.text.Normalizer

enum class ScriptureNavHitKind {
    SURAH,
    BOOK_CHAPTER,
    CHAPTER,
    VAGGA,
    VOLUME,
    VERSE,
    PASSAGE,
}

data class ScriptureNavHit(
    val kind: ScriptureNavHitKind,
    val title: String,
    val subtitle: String,
    val chapterIndex: Int,
    val pageIndex: Int,
    val targetVolumeNumber: Int? = null,
    val rightLabel: String = "",
    val isRtl: Boolean = false,
    val matchTerm: String = "",
)

internal data class NormalizedChapterEntry(
    val chapter: ScriptureChapter,
    val startPageIndex: Int,
    val normalizedTitle: String,
    val bookKey: String,
    val bookOrder: Int,
    val chapterNumInBook: Int?,
)

internal data class NormalizedPageEntry(
    val page: ScripturePage,
    val normalizedText: String,
)

/**
 * Cached, edition-isolated offline search engine shared across ALL 6 religious books:
 * Quran, Bible, Bhagavad Gita, Dhammapada, Torah, and Tazkirul Quran.
 *
 * Built once per loaded `LoadedScriptureContent` instance so typing never rebuilds the index.
 */
class ScriptureSearchIndex internal constructor(
    val scriptureId: String,
    val languageCode: String,
    private val chapters: List<NormalizedChapterEntry>,
    private val pages: List<NormalizedPageEntry>,
    private val bookNameToFirstIdx: List<Pair<String, Int>>, // (normalizedBookName, bookOrder)
    private val surahs: List<SurahMetadata>,
    private val tafsirIndex: Map<Int, List<TafsirLookupResult>>,
    private val tafsirVolumes: List<CompanionVolume>,
) {
    val isQuran: Boolean get() = scriptureId == "scripture_quran"
    val isBible: Boolean get() = scriptureId == "scripture_bible"
    val isGita: Boolean get() = scriptureId == "scripture_gita"
    val isDhammapada: Boolean get() = scriptureId == "scripture_dhammapada"
    val isTorah: Boolean get() = scriptureId == "scripture_torah"
    val isTafsir: Boolean get() = scriptureId.startsWith("tazkirul_quran") || scriptureId.startsWith("al_mukhtasar")
    val isVeda: Boolean
        get() = scriptureId == "scripture_rigveda" ||
            scriptureId == "scripture_samaveda" ||
            scriptureId == "scripture_yajurveda" ||
            scriptureId == "scripture_atharvaveda"

    fun suggestions(limit: Int = 30): List<ScriptureNavHit> {
        return when {
            isQuran -> surahs.take(limit).map { s ->
                val chIdx = (s.number - 1).coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
                val pg = chapters.getOrNull(chIdx)?.startPageIndex ?: 0
                ScriptureNavHit(
                    kind = ScriptureNavHitKind.SURAH,
                    title = "${s.number}. ${s.nameEn}",
                    subtitle = "${s.nameHi} · ${s.ayahCount} verses",
                    chapterIndex = chIdx,
                    pageIndex = pg,
                    rightLabel = s.nameAr,
                    isRtl = false,
                )
            }
            isTafsir -> buildList {
                tafsirVolumes.forEach { vol ->
                    add(
                        ScriptureNavHit(
                            kind = ScriptureNavHitKind.VOLUME,
                            title = vol.title,
                            subtitle = vol.arabicTitle,
                            chapterIndex = 0,
                            pageIndex = 0,
                            targetVolumeNumber = vol.volumeNumber,
                            rightLabel = "Vol ${vol.volumeNumber}",
                            isRtl = false,
                        )
                    )
                }
                chapters.take((limit - tafsirVolumes.size).coerceAtLeast(0)).forEach { c ->
                    add(
                        ScriptureNavHit(
                            kind = ScriptureNavHitKind.CHAPTER,
                            title = c.chapter.title,
                            subtitle = "Page ${c.startPageIndex + 1}",
                            chapterIndex = c.chapter.index,
                            pageIndex = c.startPageIndex,
                            rightLabel = "p.${c.startPageIndex + 1}",
                            isRtl = c.chapter.isRtl,
                        )
                    )
                }
            }
            isBible || isTorah -> {
                // Show first chapter of each distinct book (Genesis, Exodus, ... Matthew, John...)
                val seen = HashSet<Int>()
                chapters.filter { seen.add(it.bookOrder) }.take(limit).map { c ->
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.BOOK_CHAPTER,
                        title = cleanBookDisplayName(c.chapter.title),
                        subtitle = "Starts at page ${c.startPageIndex + 1}",
                        chapterIndex = c.chapter.index,
                        pageIndex = c.startPageIndex,
                        rightLabel = "Book ${c.bookOrder}",
                        isRtl = c.chapter.isRtl,
                    )
                }
            }
            isDhammapada -> chapters.take(limit).map { c ->
                ScriptureNavHit(
                    kind = ScriptureNavHitKind.VAGGA,
                    title = c.chapter.title,
                    subtitle = "Page ${c.startPageIndex + 1}",
                    chapterIndex = c.chapter.index,
                    pageIndex = c.startPageIndex,
                    rightLabel = "p.${c.startPageIndex + 1}",
                    isRtl = false,
                )
            }
            else -> chapters.take(limit).map { c ->
                ScriptureNavHit(
                    kind = ScriptureNavHitKind.CHAPTER,
                    title = c.chapter.title,
                    subtitle = "Page ${c.startPageIndex + 1}",
                    chapterIndex = c.chapter.index,
                    pageIndex = c.startPageIndex,
                    rightLabel = "p.${c.startPageIndex + 1}",
                    isRtl = c.chapter.isRtl,
                )
            }
        }
    }

    fun search(rawQuery: String, maxNavHits: Int = 35, maxPassageHits: Int = 60): List<ScriptureNavHit> {
        val q = rawQuery.trim()
        if (q.isEmpty()) return suggestions(25)
        val normQ = normalizeText(q)

        val navHits = when {
            isQuran -> searchQuranNav(q, normQ, maxNavHits)
            isBible || isTorah -> searchBibleOrTorahNav(q, normQ, maxNavHits)
            isGita -> searchGitaNav(q, normQ, maxNavHits)
            isDhammapada -> searchDhammapadaNav(q, normQ, maxNavHits)
            isTafsir -> searchTafsirNav(q, normQ, maxNavHits)
            isVeda -> searchVedaNav(q, normQ, maxNavHits)
            else -> searchGenericChapterNav(q, normQ, maxNavHits)
        }

        // Full-text passage search across active edition only (never mixes editions!)
        val passageHits = ArrayList<ScriptureNavHit>()
        if (normQ.length >= 2 && !isPureVerseReference(q)) {
            for (entry in pages) {
                val p = entry.page
                val idx = entry.normalizedText.indexOf(normQ)
                if (idx >= 0) {
                    val snippet = extractSnippet(p.text, q, idx, p.isRtl)
                    passageHits.add(
                        ScriptureNavHit(
                            kind = ScriptureNavHitKind.PASSAGE,
                            title = p.chapterTitle,
                            subtitle = snippet,
                            chapterIndex = p.chapterIndex,
                            pageIndex = p.pageIndex,
                            rightLabel = "p.${p.pageIndex + 1}",
                            isRtl = p.isRtl,
                            matchTerm = q,
                        )
                    )
                    if (passageHits.size >= maxPassageHits) break
                }
            }
        }

        return (navHits + passageHits).distinctBy {
            "${it.targetVolumeNumber ?: -1}:${it.chapterIndex}:${it.pageIndex}:${it.kind}:${it.title}"
        }
    }

    private fun searchQuranNav(q: String, normQ: String, limit: Int): List<ScriptureNavHit> {
        val hits = ArrayList<ScriptureNavHit>()
        val refMatch = SURAH_AYAH_REGEX.matchEntire(q)
        if (refMatch != null) {
            val sNum = refMatch.groupValues[1].toIntOrNull()
            val aNum = refMatch.groupValues[2].toIntOrNull()
            val surah = sNum?.let { n -> surahs.firstOrNull { it.number == n } }
            if (surah != null && aNum != null && aNum in 1..surah.ayahCount) {
                val chIdx = (surah.number - 1).coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
                val pg = findVersePageInChapter(chIdx, aNum)
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.VERSE,
                        title = "${surah.nameEn} · Ayah $aNum",
                        subtitle = "${surah.number}:$aNum · Page ${pg + 1}",
                        chapterIndex = chIdx,
                        pageIndex = pg,
                        rightLabel = surah.nameAr,
                        matchTerm = q,
                    )
                )
                return hits
            }
        }

        val num = q.toIntOrNull()
        if (num != null) {
            val exact = surahs.firstOrNull { it.number == num }
            if (exact != null) {
                val chIdx = (exact.number - 1).coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
                val pg = chapters.getOrNull(chIdx)?.startPageIndex ?: 0
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.SURAH,
                        title = "${exact.number}. ${exact.nameEn}",
                        subtitle = "${exact.nameHi} · ${exact.ayahCount} verses",
                        chapterIndex = chIdx,
                        pageIndex = pg,
                        rightLabel = exact.nameAr,
                        matchTerm = q,
                    )
                )
            }
            surahs.filter { it.number.toString().startsWith(q) && it.number != num }
                .take((limit - hits.size).coerceAtLeast(0))
                .forEach { s ->
                    val chIdx = (s.number - 1).coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
                    val pg = chapters.getOrNull(chIdx)?.startPageIndex ?: 0
                    hits.add(
                        ScriptureNavHit(
                            kind = ScriptureNavHitKind.SURAH,
                            title = "${s.number}. ${s.nameEn}",
                            subtitle = "${s.nameHi} · ${s.ayahCount} verses",
                            chapterIndex = chIdx,
                            pageIndex = pg,
                            rightLabel = s.nameAr,
                            matchTerm = q,
                        )
                    )
                }
            return hits
        }

        val compactQ = compactToken(normQ)
        val rawArStripped = stripArabicMarks(q)
        for (s in surahs) {
            val matched = compactToken(normalizeText(s.nameEn)).contains(compactQ) ||
                compactToken(normalizeText(s.aliases)).contains(compactQ) ||
                s.nameAr.contains(q) ||
                stripArabicMarks(s.nameAr).contains(rawArStripped) ||
                s.nameHi.contains(q) ||
                s.nameUr.contains(q)
            if (matched) {
                val chIdx = (s.number - 1).coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
                val pg = chapters.getOrNull(chIdx)?.startPageIndex ?: 0
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.SURAH,
                        title = "${s.number}. ${s.nameEn}",
                        subtitle = "${s.nameHi} · ${s.ayahCount} verses",
                        chapterIndex = chIdx,
                        pageIndex = pg,
                        rightLabel = s.nameAr,
                        matchTerm = q,
                    )
                )
                if (hits.size >= limit) break
            }
        }
        return hits
    }

    private fun searchBibleOrTorahNav(q: String, normQ: String, limit: Int): List<ScriptureNavHit> {
        val hits = ArrayList<ScriptureNavHit>()

        // 1. Parse "John 3:16", "Genesis 1", "Exodus 3", "Deuteronomy 6", "1 John 2:3", "उत्पत्ति 1:1"
        val ref = BIBLE_REF_REGEX.matchEntire(q.trim())
        if (ref != null) {
            val bookPart = normalizeText(ref.groupValues[1])
            val chNum = ref.groupValues[2].toIntOrNull()
            val vNum = ref.groupValues[3].toIntOrNull()
            val matchedBookOrder = findMatchingBookOrder(bookPart)
            if (matchedBookOrder != null && chNum != null) {
                val target = chapters.firstOrNull { it.bookOrder == matchedBookOrder && it.chapterNumInBook == chNum }
                if (target != null) {
                    val pg = if (vNum != null) findVersePageInChapter(target.chapter.index, vNum) else target.startPageIndex
                    hits.add(
                        ScriptureNavHit(
                            kind = if (vNum != null) ScriptureNavHitKind.VERSE else ScriptureNavHitKind.BOOK_CHAPTER,
                            title = if (vNum != null) "${target.chapter.title} · Verse $vNum" else target.chapter.title,
                            subtitle = "Page ${pg + 1}",
                            chapterIndex = target.chapter.index,
                            pageIndex = pg,
                            rightLabel = "p.${pg + 1}",
                            isRtl = target.chapter.isRtl,
                            matchTerm = q,
                        )
                    )
                    return hits
                }
            }
        }

        // 2. Book number match (1-66 for Bible, 1-5 for Torah)
        val bareNum = q.toIntOrNull()
        if (bareNum != null) {
            val byBookNum = chapters.firstOrNull { it.bookOrder == bareNum && it.chapterNumInBook == 1 }
            if (byBookNum != null) {
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.BOOK_CHAPTER,
                        title = byBookNum.chapter.title,
                        subtitle = "Book $bareNum · Page ${byBookNum.startPageIndex + 1}",
                        chapterIndex = byBookNum.chapter.index,
                        pageIndex = byBookNum.startPageIndex,
                        rightLabel = "Book $bareNum",
                        isRtl = byBookNum.chapter.isRtl,
                        matchTerm = q,
                    )
                )
            }
            val byChapterOrdinal = chapters.firstOrNull { it.chapterNumInBook == bareNum }
            if (byChapterOrdinal != null && byChapterOrdinal.chapter.index != byBookNum?.chapter?.index) {
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.CHAPTER,
                        title = byChapterOrdinal.chapter.title,
                        subtitle = "Chapter $bareNum · Page ${byChapterOrdinal.startPageIndex + 1}",
                        chapterIndex = byChapterOrdinal.chapter.index,
                        pageIndex = byChapterOrdinal.startPageIndex,
                        rightLabel = "p.${byChapterOrdinal.startPageIndex + 1}",
                        isRtl = byChapterOrdinal.chapter.isRtl,
                        matchTerm = q,
                    )
                )
            }
            return hits
        }

        // 3. Book/Chapter title match
        val compactQ = compactToken(normQ)
        for (c in chapters) {
            if (c.normalizedTitle.contains(normQ) ||
                compactToken(c.normalizedTitle).contains(compactQ) ||
                (c.bookKey.isNotEmpty() && c.bookKey.contains(compactQ))
            ) {
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.BOOK_CHAPTER,
                        title = c.chapter.title,
                        subtitle = "Book ${c.bookOrder} · Page ${c.startPageIndex + 1}",
                        chapterIndex = c.chapter.index,
                        pageIndex = c.startPageIndex,
                        rightLabel = "p.${c.startPageIndex + 1}",
                        isRtl = c.chapter.isRtl,
                        matchTerm = q,
                    )
                )
                if (hits.size >= limit) break
            }
        }
        return hits
    }

    private fun searchGitaNav(q: String, normQ: String, limit: Int): List<ScriptureNavHit> {
        val hits = ArrayList<ScriptureNavHit>()
        // Support "2:47", "2.47", "18:66", "श्लोक 2.47"
        val stripped = q.replace(Regex("(?:verse|shloka|sloka|श्लोक|ch|chapter|अध्याय)", RegexOption.IGNORE_CASE), "").trim()
        val ref = SURAH_AYAH_REGEX.matchEntire(stripped)
        if (ref != null) {
            val chNum = ref.groupValues[1].toIntOrNull()
            val vNum = ref.groupValues[2].toIntOrNull()
            if (chNum != null && chNum in 1..chapters.size && vNum != null) {
                val target = chapters[chNum - 1]
                val pg = findGitaShlokaPage(target.chapter.index, chNum, vNum)
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.VERSE,
                        title = "Chapter $chNum · Verse $vNum",
                        subtitle = "${target.chapter.title} · Page ${pg + 1}",
                        chapterIndex = target.chapter.index,
                        pageIndex = pg,
                        rightLabel = "$chNum:$vNum",
                        isRtl = false,
                        matchTerm = q,
                    )
                )
                return hits
            }
        }

        val chNum = stripped.toIntOrNull()
        if (chNum != null) {
            val exact = chapters.getOrNull(chNum - 1)
            if (exact != null) {
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.CHAPTER,
                        title = exact.chapter.title,
                        subtitle = "Chapter $chNum · Page ${exact.startPageIndex + 1}",
                        chapterIndex = exact.chapter.index,
                        pageIndex = exact.startPageIndex,
                        rightLabel = "p.${exact.startPageIndex + 1}",
                        matchTerm = q,
                    )
                )
                return hits
            }
        }

        // Chapter name match (Sanskrit or English title)
        val compactQ = compactToken(normQ)
        for (c in chapters) {
            if (c.normalizedTitle.contains(normQ) || compactToken(c.normalizedTitle).contains(compactQ)) {
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.CHAPTER,
                        title = c.chapter.title,
                        subtitle = "Page ${c.startPageIndex + 1}",
                        chapterIndex = c.chapter.index,
                        pageIndex = c.startPageIndex,
                        rightLabel = "p.${c.startPageIndex + 1}",
                        matchTerm = q,
                    )
                )
                if (hits.size >= limit) break
            }
        }
        return hits
    }

    private fun searchDhammapadaNav(q: String, normQ: String, limit: Int): List<ScriptureNavHit> {
        val hits = ArrayList<ScriptureNavHit>()
        val isExplicitVerse = Regex("^(?:verse|v|gatha)\\s*\\.?\\s*(\\d{1,3})$", RegexOption.IGNORE_CASE).matchEntire(q)
        val isExplicitVagga = Regex("^(?:vagga|ch|chapter)\\s*\\.?\\s*(\\d{1,2})$", RegexOption.IGNORE_CASE).matchEntire(q)

        val num = isExplicitVerse?.groupValues?.get(1)?.toIntOrNull()
            ?: isExplicitVagga?.groupValues?.get(1)?.toIntOrNull()
            ?: q.toIntOrNull()

        if (num != null) {
            // Vagga match (1..26) unless user explicitly wrote "verse N"
            if (isExplicitVerse == null && num in 1..chapters.size) {
                val c = chapters[num - 1]
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.VAGGA,
                        title = c.chapter.title,
                        subtitle = "Vagga $num · Page ${c.startPageIndex + 1}",
                        chapterIndex = c.chapter.index,
                        pageIndex = c.startPageIndex,
                        rightLabel = "p.${c.startPageIndex + 1}",
                        matchTerm = q,
                    )
                )
            }
            // Exact Dhammapada verse match (1..423)
            if (isExplicitVagga == null && num in 1..423) {
                val versePage = findDhammapadaVersePage(num)
                if (versePage != null) {
                    hits.add(
                        ScriptureNavHit(
                            kind = ScriptureNavHitKind.VERSE,
                            title = "Verse $num",
                            subtitle = "${versePage.chapterTitle} · Page ${versePage.pageIndex + 1}",
                            chapterIndex = versePage.chapterIndex,
                            pageIndex = versePage.pageIndex,
                            rightLabel = "v.$num",
                            matchTerm = q,
                        )
                    )
                }
            }
            if (hits.isNotEmpty()) return hits
        }

        val compactQ = compactToken(normQ)
        for (c in chapters) {
            if (c.normalizedTitle.contains(normQ) || compactToken(c.normalizedTitle).contains(compactQ)) {
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.VAGGA,
                        title = c.chapter.title,
                        subtitle = "Page ${c.startPageIndex + 1}",
                        chapterIndex = c.chapter.index,
                        pageIndex = c.startPageIndex,
                        rightLabel = "p.${c.startPageIndex + 1}",
                        matchTerm = q,
                    )
                )
                if (hits.size >= limit) break
            }
        }
        return hits
    }

    private fun searchTafsirNav(q: String, normQ: String, limit: Int): List<ScriptureNavHit> {
        val hits = ArrayList<ScriptureNavHit>()

        // 1. Explicit volume query ("vol 3", "volume 5", "v2")
        val volMatch = Regex("^(?:vol|volume|v|ج|مجلد)\\s*\\.?\\s*([1-8])$", RegexOption.IGNORE_CASE).matchEntire(q)
        if (volMatch != null) {
            val volNum = volMatch.groupValues[1].toIntOrNull()
            val vol = tafsirVolumes.firstOrNull { it.volumeNumber == volNum }
            if (vol != null) {
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.VOLUME,
                        title = vol.title,
                        subtitle = vol.arabicTitle,
                        chapterIndex = 0,
                        pageIndex = 0,
                        targetVolumeNumber = vol.volumeNumber,
                        rightLabel = "Vol ${vol.volumeNumber}",
                        matchTerm = q,
                    )
                )
                return hits
            }
        }

        // 2. Exact Surah:Ayah mapping across ALL volumes using the active commentary index
        val refMatch = SURAH_AYAH_REGEX.matchEntire(q)
        if (refMatch != null) {
            val sNum = refMatch.groupValues[1].toIntOrNull()
            val aNum = refMatch.groupValues[2].toIntOrNull()
            if (sNum != null && aNum != null) {
                val entry = tafsirIndex[sNum]?.firstOrNull { aNum in it.startAyah..it.endAyah }
                    ?: tafsirIndex[sNum]?.firstOrNull()
                if (entry != null) {
                    val surah = surahs.firstOrNull { it.number == sNum }
                    val label = if (surah != null) "${surah.nameEn} ($sNum:$aNum)" else "Surah $sNum:$aNum"
                    hits.add(
                        ScriptureNavHit(
                            kind = ScriptureNavHitKind.VERSE,
                            title = "Tafsir · $label",
                            subtitle = "Volume ${entry.volumeNumber} · Verses ${entry.startAyah}–${entry.endAyah}",
                            chapterIndex = entry.chapterIndex,
                            pageIndex = 0,
                            targetVolumeNumber = entry.volumeNumber,
                            rightLabel = "Vol ${entry.volumeNumber}",
                            matchTerm = q,
                        )
                    )
                    return hits
                }
            }
        }

        // 3. Bare number: match Volume (1..4) and Surah (1..114)
        val num = q.toIntOrNull()
        if (num != null) {
            tafsirVolumes.firstOrNull { it.volumeNumber == num }?.let { vol ->
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.VOLUME,
                        title = vol.title,
                        subtitle = vol.arabicTitle,
                        chapterIndex = 0,
                        pageIndex = 0,
                        targetVolumeNumber = vol.volumeNumber,
                        rightLabel = "Vol ${vol.volumeNumber}",
                        matchTerm = q,
                    )
                )
            }
            val surah = surahs.firstOrNull { it.number == num }
            val entry = tafsirIndex[num]?.firstOrNull()
            if (surah != null && entry != null) {
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.SURAH,
                        title = "Surah ${surah.number}: ${surah.nameEn}",
                        subtitle = "Volume ${entry.volumeNumber} · ${surah.nameAr}",
                        chapterIndex = entry.chapterIndex,
                        pageIndex = 0,
                        targetVolumeNumber = entry.volumeNumber,
                        rightLabel = "Vol ${entry.volumeNumber}",
                        matchTerm = q,
                    )
                )
            }
            if (hits.isNotEmpty()) return hits
        }

        // 4. Surah name search across ALL volumes
        val compactQ = compactToken(normQ)
        val rawAr = stripArabicMarks(q)
        for (s in surahs) {
            val matched = compactToken(normalizeText(s.nameEn)).contains(compactQ) ||
                compactToken(normalizeText(s.aliases)).contains(compactQ) ||
                s.nameAr.contains(q) ||
                stripArabicMarks(s.nameAr).contains(rawAr) ||
                s.nameHi.contains(q) ||
                s.nameUr.contains(q)
            if (matched) {
                val entry = tafsirIndex[s.number]?.firstOrNull() ?: continue
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.SURAH,
                        title = "Surah ${s.number}: ${s.nameEn}",
                        subtitle = "Volume ${entry.volumeNumber} · ${s.nameAr}",
                        chapterIndex = entry.chapterIndex,
                        pageIndex = 0,
                        targetVolumeNumber = entry.volumeNumber,
                        rightLabel = "Vol ${entry.volumeNumber}",
                        matchTerm = q,
                    )
                )
                if (hits.size >= 12) break
            }
        }

        // 5. Commentary section title search inside the currently loaded volume
        for (c in chapters) {
            if (c.normalizedTitle.contains(normQ) || stripArabicMarks(c.chapter.title).contains(rawAr)) {
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.CHAPTER,
                        title = c.chapter.title,
                        subtitle = "Current volume · Page ${c.startPageIndex + 1}",
                        chapterIndex = c.chapter.index,
                        pageIndex = c.startPageIndex,
                        rightLabel = "p.${c.startPageIndex + 1}",
                        isRtl = c.chapter.isRtl,
                        matchTerm = q,
                    )
                )
                if (hits.size >= limit) break
            }
        }
        return hits
    }

    private fun searchVedaNav(q: String, normQ: String, limit: Int): List<ScriptureNavHit> {
        val hits = ArrayList<ScriptureNavHit>()
        val cleaned = q.replace(
            Regex("(?:mandala|kanda|adhyaya|book|hymn|sukta|mantra|verse|मण्डल|काण्ड|अध्याय|सूक्त|मंत्र)", RegexOption.IGNORE_CASE),
            " "
        ).trim()

        // 1. Triple reference e.g. "1.1.1" / "10.129.1" / "12.1.1" (Rigveda / Atharvaveda)
        val tripleRef = Regex("^(\\d{1,2})\\s*[:.\\-/\\s]\\s*(\\d{1,3})\\s*[:.\\-/\\s]\\s*(\\d{1,3})$").matchEntire(cleaned)
        if (tripleRef != null) {
            val major = tripleRef.groupValues[1].toIntOrNull()
            val sukta = tripleRef.groupValues[2].toIntOrNull()
            val mantra = tripleRef.groupValues[3].toIntOrNull()
            if (major != null && sukta != null && mantra != null) {
                val targetToken = "$major.$sukta"
                val ch = chapters.firstOrNull { it.chapter.title.contains("($targetToken)") }
                    ?: chapters.firstOrNull { it.chapter.title.contains(" $major ") && it.chapter.title.contains(" $sukta ") }
                if (ch != null) {
                    val pg = findVedaMantraPage(ch.chapter.index, "$major.$sukta.$mantra", mantra)
                    hits.add(
                        ScriptureNavHit(
                            kind = ScriptureNavHitKind.VERSE,
                            title = "Mantra $major.$sukta.$mantra",
                            subtitle = "${ch.chapter.title} · Page ${pg + 1}",
                            chapterIndex = ch.chapter.index,
                            pageIndex = pg,
                            rightLabel = "$major.$sukta.$mantra",
                            matchTerm = q,
                        )
                    )
                    return hits
                }
            }
        }

        // 2. Pair reference e.g. "10.129" (Rigveda/AV sukta) OR "40.1" (Yajurveda adhyaya.mantra)
        val pairRef = SURAH_AYAH_REGEX.matchEntire(cleaned)
        if (pairRef != null) {
            val a = pairRef.groupValues[1].toIntOrNull()
            val b = pairRef.groupValues[2].toIntOrNull()
            if (a != null && b != null) {
                if (scriptureId == "scripture_yajurveda") {
                    val ch = chapters.getOrNull(a - 1)
                    if (ch != null) {
                        val pg = findVedaMantraPage(ch.chapter.index, "$a.$b", b)
                        hits.add(
                            ScriptureNavHit(
                                kind = ScriptureNavHitKind.VERSE,
                                title = "Mantra $a.$b",
                                subtitle = "${ch.chapter.title} · Page ${pg + 1}",
                                chapterIndex = ch.chapter.index,
                                pageIndex = pg,
                                rightLabel = "$a.$b",
                                matchTerm = q,
                            )
                        )
                        return hits
                    }
                } else {
                    val ch = chapters.firstOrNull { it.chapter.title.contains("($a.$b)") }
                    if (ch != null) {
                        hits.add(
                            ScriptureNavHit(
                                kind = ScriptureNavHitKind.CHAPTER,
                                title = ch.chapter.title,
                                subtitle = "Page ${ch.startPageIndex + 1}",
                                chapterIndex = ch.chapter.index,
                                pageIndex = ch.startPageIndex,
                                rightLabel = "$a.$b",
                                matchTerm = q,
                            )
                        )
                        return hits
                    }
                }
            }
        }

        // 3. Bare number: Yajurveda Adhyaya / Samaveda mantra / Rigveda/AV major book
        val num = cleaned.toIntOrNull()
        if (num != null) {
            if (scriptureId == "scripture_yajurveda") {
                chapters.getOrNull(num - 1)?.let { ch ->
                    hits.add(
                        ScriptureNavHit(
                            kind = ScriptureNavHitKind.CHAPTER,
                            title = ch.chapter.title,
                            subtitle = "Adhyaya $num · Page ${ch.startPageIndex + 1}",
                            chapterIndex = ch.chapter.index,
                            pageIndex = ch.startPageIndex,
                            rightLabel = "p.${ch.startPageIndex + 1}",
                            matchTerm = q,
                        )
                    )
                    return hits
                }
            } else {
                val firstInMajor = chapters.firstOrNull { it.chapter.title.contains("($num.1)") }
                if (firstInMajor != null) {
                    hits.add(
                        ScriptureNavHit(
                            kind = ScriptureNavHitKind.CHAPTER,
                            title = firstInMajor.chapter.title,
                            subtitle = "Starts at page ${firstInMajor.startPageIndex + 1}",
                            chapterIndex = firstInMajor.chapter.index,
                            pageIndex = firstInMajor.startPageIndex,
                            rightLabel = "$num.1",
                            matchTerm = q,
                        )
                    )
                }
                if (scriptureId == "scripture_samaveda") {
                    val marker = Regex("(^|\\n)\\s*(?:मंत्र\\s*)?$num\\b")
                    val pg = pages.firstOrNull { marker.containsMatchIn(it.page.text) }?.page
                    if (pg != null) {
                        hits.add(
                            ScriptureNavHit(
                                kind = ScriptureNavHitKind.VERSE,
                                title = "Mantra $num",
                                subtitle = "${pg.chapterTitle} · Page ${pg.pageIndex + 1}",
                                chapterIndex = pg.chapterIndex,
                                pageIndex = pg.pageIndex,
                                rightLabel = "m.$num",
                                matchTerm = q,
                            )
                        )
                    }
                }
                if (hits.isNotEmpty()) return hits
            }
        }

        // 4. Fallback chapter/hymn title search
        return searchGenericChapterNav(q, normQ, limit)
    }

    private fun findVedaMantraPage(chapterIndex: Int, exactRef: String, fallbackNum: Int): Int {
        val startPage = chapters.getOrNull(chapterIndex)?.startPageIndex ?: 0
        val marker = Regex("(^|\\n)\\s*(?:मंत्र\\s*)?${Regex.escape(exactRef)}\\b")
        for (i in startPage until pages.size) {
            val p = pages[i].page
            if (p.chapterIndex > chapterIndex) break
            if (marker.containsMatchIn(p.text)) return p.pageIndex
        }
        return findVersePageInChapter(chapterIndex, fallbackNum)
    }

    private fun searchGenericChapterNav(q: String, normQ: String, limit: Int): List<ScriptureNavHit> {
        val hits = ArrayList<ScriptureNavHit>()
        for (c in chapters) {
            if (c.normalizedTitle.contains(normQ)) {
                hits.add(
                    ScriptureNavHit(
                        kind = ScriptureNavHitKind.CHAPTER,
                        title = c.chapter.title,
                        subtitle = "Page ${c.startPageIndex + 1}",
                        chapterIndex = c.chapter.index,
                        pageIndex = c.startPageIndex,
                        rightLabel = "p.${c.startPageIndex + 1}",
                        isRtl = c.chapter.isRtl,
                        matchTerm = q,
                    )
                )
                if (hits.size >= limit) break
            }
        }
        return hits
    }

    private fun findMatchingBookOrder(bookPart: String): Int? {
        val compactPart = compactToken(bookPart)
        if (compactPart.isEmpty()) return null
        // Exact match first
        bookNameToFirstIdx.firstOrNull { it.first == compactPart }?.let { return it.second }
        // Prefix match (e.g., "Gen", "Exod", "Matt", "Deut", "Ps", "उत्प")
        bookNameToFirstIdx.firstOrNull { it.first.startsWith(compactPart) }?.let { return it.second }
        // Substring match
        return bookNameToFirstIdx.firstOrNull { it.first.contains(compactPart) }?.second
    }

    private fun findVersePageInChapter(chapterIndex: Int, verseNum: Int): Int {
        val startPage = chapters.getOrNull(chapterIndex)?.startPageIndex ?: 0
        if (verseNum <= 1) return startPage
        val marker = Regex("(^|\\n)\\s*$verseNum\\.")
        for (i in startPage until pages.size) {
            val p = pages[i].page
            if (p.chapterIndex > chapterIndex) break
            if (marker.containsMatchIn(p.text)) return p.pageIndex
        }
        return startPage
    }

    private fun findGitaShlokaPage(chapterIndex: Int, chNum: Int, vNum: Int): Int {
        val startPage = chapters.getOrNull(chapterIndex)?.startPageIndex ?: 0
        val marker = Regex("(?:श्लोक\\s*$chNum\\.$vNum\\b|Verse\\s*$chNum\\.$vNum\\b|।\\s*$chNum\\.$vNum\\s*।)", RegexOption.IGNORE_CASE)
        for (i in startPage until pages.size) {
            val p = pages[i].page
            if (p.chapterIndex > chapterIndex) break
            if (marker.containsMatchIn(p.text)) return p.pageIndex
        }
        return findVersePageInChapter(chapterIndex, vNum)
    }

    private fun findDhammapadaVersePage(verseNum: Int): ScripturePage? {
        val marker = Regex("(^|\\n)\\s*$verseNum\\.(\\s|$)")
        return pages.firstOrNull { marker.containsMatchIn(it.page.text) }?.page
    }

    private fun extractSnippet(rawText: String, query: String, normMatchIdx: Int, isRtl: Boolean): String {
        val approxIdx = rawText.lowercase().indexOf(query.lowercase()).takeIf { it >= 0 }
            ?: normMatchIdx.coerceIn(0, (rawText.length - 1).coerceAtLeast(0))
        val start = (approxIdx - 44).coerceAtLeast(0)
        val end = (approxIdx + query.length + 76).coerceAtMost(rawText.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < rawText.length) "…" else ""
        val clean = rawText.substring(start, end)
            .replace('\n', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (isRtl) clean else "$prefix$clean$suffix"
    }

    private fun isPureVerseReference(q: String): Boolean =
        SURAH_AYAH_REGEX.matches(q) ||
            BIBLE_REF_REGEX.matches(q) ||
            Regex("^\\d{1,2}\\s*[:.\\-/\\s]\\s*\\d{1,3}\\s*[:.\\-/\\s]\\s*\\d{1,3}$").matches(q)

    companion object {
        private val SURAH_AYAH_REGEX = Regex("^(\\d{1,3})\\s*[:/.\\-\\s]\\s*(\\d{1,3})$")
        private val BIBLE_REF_REGEX = Regex("^([1-3]?\\s*[\\p{L}]+(?:\\s+[\\p{L}]+)*)\\s+(\\d{1,3})(?:\\s*[:.]\\s*(\\d{1,3}))?$")
        private val ARABIC_MARKS = Regex("[\\u064B-\\u065F\\u0670\\u0640]")
        private val HEBREW_MARKS = Regex("[\\u0591-\\u05C7]")
        private val COMBINING_LATIN = Regex("[\\u0300-\\u036F]")

        fun normalizeText(s: String): String {
            val lowered = s.lowercase()
            val noSemitic = ARABIC_MARKS.replace(HEBREW_MARKS.replace(lowered, ""), "")
                .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا").replace("ٱ", "ا")
            // Strip Latin diacritics (so "Appamadavagga" matches "Appamādavagga") while keeping Devanagari combining signs intact
            val sb = StringBuilder(noSemitic.length)
            for (ch in noSemitic) {
                if (ch in '\u00C0'..'\u024F' || ch in '\u1E00'..'\u1EFF') {
                    val dec = Normalizer.normalize(ch.toString(), Normalizer.Form.NFD)
                    sb.append(COMBINING_LATIN.replace(dec, ""))
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun stripArabicMarks(s: String): String =
            ARABIC_MARKS.replace(s, "")
                .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا").replace("ٱ", "ا")

        private fun compactToken(s: String): String =
            s.replace(Regex("[\\s\\-_.:,;'\"()—–]+"), "")

        private fun cleanBookDisplayName(chapterTitle: String): String =
            chapterTitle
                .replace(Regex("\\s*\\([^)]*\\)\\s*$"), "")
                .replace(Regex("\\s+\\d+$"), "")
                .trim()
                .ifBlank { chapterTitle }

        fun build(
            content: LoadedScriptureContent,
            surahs: List<SurahMetadata> = emptyList(),
            tafsirIndex: Map<Int, List<TafsirLookupResult>> = emptyMap(),
            tafsirVolumes: List<CompanionVolume> = emptyList(),
        ): ScriptureSearchIndex {
            val isBibleOrTorah = content.scriptureId == "scripture_bible" || content.scriptureId == "scripture_torah"
            var bookOrder = 0
            var lastBookName = ""
            val bookAliases = ArrayList<Pair<String, Int>>()
            val seenAlias = HashSet<String>()

            val indexedChapters = content.chapters.map { ch ->
                val startPg = content.chapterStartPages.getOrElse(ch.index) { 0 }
                val normTitle = normalizeText(ch.title)
                var chNumInBook: Int? = null
                var bookKey = ""
                if (isBibleOrTorah) {
                    val extracted = parseBibleOrTorahTitle(ch.title)
                    if (extracted != null) {
                        val (enName, nativeName, num) = extracted
                        chNumInBook = num
                        if (enName != lastBookName) {
                            bookOrder++
                            lastBookName = enName
                            val enKey = compactToken(normalizeText(enName))
                            if (seenAlias.add(enKey)) bookAliases.add(enKey to bookOrder)
                            if (nativeName.isNotBlank()) {
                                val natKey = compactToken(normalizeText(nativeName))
                                if (seenAlias.add(natKey)) bookAliases.add(natKey to bookOrder)
                            }
                            // Common Hebrew/Hindi aliases
                            extraBookAliases(enName).forEach { alias ->
                                val ak = compactToken(normalizeText(alias))
                                if (seenAlias.add(ak)) bookAliases.add(ak to bookOrder)
                            }
                        }
                        bookKey = compactToken(normalizeText("$enName $nativeName"))
                    }
                }
                NormalizedChapterEntry(
                    chapter = ch,
                    startPageIndex = startPg,
                    normalizedTitle = normTitle,
                    bookKey = bookKey,
                    bookOrder = bookOrder,
                    chapterNumInBook = chNumInBook,
                )
            }

            val indexedPages = content.pages.map { p ->
                NormalizedPageEntry(page = p, normalizedText = normalizeText(p.text))
            }

            return ScriptureSearchIndex(
                scriptureId = content.scriptureId,
                languageCode = content.languageCode,
                chapters = indexedChapters,
                pages = indexedPages,
                bookNameToFirstIdx = bookAliases,
                surahs = surahs,
                tafsirIndex = tafsirIndex,
                tafsirVolumes = tafsirVolumes,
            )
        }

        /**
         * Parses all actual bundled Bible & Torah chapter title formats:
         * - `Genesis 1 (Bereshit (בראשית))`
         * - `Matthew 5 (Κατὰ Μαθθαῖον)`
         * - `Bereshit (בראשית) — Genesis 1`
         * - `उत्पत्ति (Genesis) 1`
         */
        private fun parseBibleOrTorahTitle(title: String): Triple<String, String, Int>? {
            // Format A: "उत्पत्ति (Genesis) 1"
            Regex("^(.+?)\\s*\\(([1-3]?\\s*[A-Za-z ]+?)\\)\\s*(\\d{1,3})$").matchEntire(title.trim())?.let {
                return Triple(it.groupValues[2].trim(), it.groupValues[1].trim(), it.groupValues[3].toInt())
            }
            // Format B: "Bereshit (בראשית) — Genesis 1"
            Regex("^(.+?)\\s*—\\s*([A-Za-z ]+?)\\s+(\\d{1,3})$").matchEntire(title.trim())?.let {
                return Triple(it.groupValues[2].trim(), it.groupValues[1].trim(), it.groupValues[3].toInt())
            }
            // Format C: "Genesis 1 (Bereshit (בראשית))" or "1 John 2 (...)"
            Regex("^([1-3]?\\s*[A-Za-z ]+?)\\s+(\\d{1,3})(?:\\s*\\((.*)\\))?$").matchEntire(title.trim())?.let {
                return Triple(it.groupValues[1].trim(), it.groupValues[3].trim(), it.groupValues[2].toInt())
            }
            return null
        }

        private fun extraBookAliases(enName: String): List<String> = when (enName.lowercase()) {
            "genesis" -> listOf("bereshit", "bereishit", "उत्पत्ति")
            "exodus" -> listOf("shemot", "shemoth", "निर्गमन")
            "leviticus" -> listOf("vayikra", "लैव्यव्यवस्था")
            "numbers" -> listOf("bamidbar", "गिनती")
            "deuteronomy" -> listOf("devarim", "व्यवस्थाविवरण")
            "psalms" -> listOf("psalm", "tehillim", "भजन संहिता")
            "matthew" -> listOf("matt", "मत्ती")
            "john" -> listOf("यूहन्ना")
            else -> emptyList()
        }
    }
}

object ScriptureSearchCache {
    private val cache = object : LinkedHashMap<String, ScriptureSearchIndex>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ScriptureSearchIndex>?): Boolean {
            return size > 4
        }
    }

    fun getOrBuild(
        content: LoadedScriptureContent,
        surahs: List<SurahMetadata> = emptyList(),
        tafsirIndex: Map<Int, List<TafsirLookupResult>> = emptyMap(),
        tafsirVolumes: List<CompanionVolume> = emptyList(),
    ): ScriptureSearchIndex {
        val key = "${content.scriptureId}::${content.languageCode}::${content.pages.size}::${tafsirVolumes.size}"
        synchronized(cache) {
            cache[key]?.let { return it }
        }
        val built = ScriptureSearchIndex.build(content, surahs, tafsirIndex, tafsirVolumes)
        synchronized(cache) {
            cache[key] = built
        }
        return built
    }

    fun clear() {
        synchronized(cache) { cache.clear() }
    }
}
