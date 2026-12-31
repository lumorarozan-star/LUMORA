package com.example.data.religious

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream

class ReligiousRepository(
    private val context: Context,
    private val dao: ReligiousDao,
) {
    private val contentCache = object : LinkedHashMap<String, LoadedScriptureContent>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LoadedScriptureContent>?): Boolean {
            return size > 4
        }
    }

    @Volatile
    private var cachedManifest: ReligiousManifest? = null

    @Volatile
    private var cachedSurahs: List<SurahMetadata>? = null

    private val tafsirIndexCache = HashMap<String, Map<Int, List<TafsirLookupResult>>>()

    val allProgress: Flow<List<ScriptureProgressEntity>> = dao.observeAllProgress()
    val allModeProgress: Flow<List<com.example.data.local.ReadingModeProgressEntity>> = dao.observeAllModeProgress()
    val allBookmarks: Flow<List<ScriptureBookmarkEntity>> = dao.observeAllBookmarks()
    val allPreferences: Flow<List<ScripturePreferenceEntity>> = dao.observeAllPreferences()

    fun loadManifest(): ReligiousManifest {
        cachedManifest?.let { return it }
        synchronized(this) {
            cachedManifest?.let { return it }
            val jsonText = context.assets.open(MANIFEST_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val parsed = parseManifest(jsonText)
            cachedManifest = parsed
            return parsed
        }
    }

    fun getCategories(): List<ReligiousCategory> = loadManifest().categories

    fun getCompanionBooks(): List<CompanionBook> = loadManifest().companionBooks

    fun getCompanionBookForReligion(religionId: String): CompanionBook? =
        loadManifest().companionBooks.firstOrNull { it.religionId == religionId }

    fun getCompanionBooksForReligion(religionId: String): List<CompanionBook> =
        loadManifest().companionBooks.filter { it.religionId == religionId }

    fun getCompanionBookById(bookId: String): CompanionBook? =
        loadManifest().companionBooks.firstOrNull { it.bookId == bookId }

    private fun companionBookIdForScripture(scriptureId: String): String? = when {
        scriptureId.startsWith("al_mukhtasar") -> "al_mukhtasar"
        scriptureId.startsWith("tazkirul_quran") -> "tazkirul_quran"
        else -> null
    }

    fun getCategoryByReligionId(religionId: String): ReligiousCategory? =
        loadManifest().categories.firstOrNull { it.religionId == religionId }

    fun getCategoryByScriptureId(scriptureId: String): ReligiousCategory? =
        loadManifest().categories.firstOrNull { it.scriptureId == scriptureId }
            ?: loadManifest().additionalScriptures.firstOrNull { it.scriptureId == scriptureId }

    fun getAdditionalScriptures(): List<ReligiousCategory> = loadManifest().additionalScriptures

    fun getAdditionalScripturesForReligion(religionId: String): List<ReligiousCategory> =
        loadManifest().additionalScriptures.filter { it.religionId == religionId }

    fun loadSurahMetadata(): List<SurahMetadata> {
        cachedSurahs?.let { return it }
        synchronized(this) {
            cachedSurahs?.let { return it }
            val text = context.assets.open(SURAH_META_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(text)
            val arr = root.optJSONArray("surahs") ?: JSONArray()
            val list = ArrayList<SurahMetadata>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    SurahMetadata(
                        number = o.optInt("number"),
                        nameEn = o.optString("en"),
                        nameAr = o.optString("ar"),
                        nameHi = o.optString("hi"),
                        nameUr = o.optString("ur"),
                        ayahCount = o.optInt("ayahCount"),
                        revelation = o.optString("revelation"),
                        aliases = o.optString("aliases"),
                    )
                )
            }
            cachedSurahs = list
            return list
        }
    }

    /**
     * Instant offline Surah search supporting:
     * - Surah number (1-114)
     * - Ayah jump syntax (e.g., "2:255", "18:10", "2 255")
     * - English, Arabic, Hindi, Urdu names and common aliases
     */
    fun searchSurahs(rawQuery: String): List<QuranSearchResult> {
        val surahs = loadSurahMetadata()
        val q = rawQuery.trim()
        if (q.isEmpty()) return surahs.map { QuranSearchResult(it) }

        // Check Ayah reference like "2:255" or "2 255" or "18:10"
        val ayahRef = Regex("^(\\d{1,3})\\s*[:/.\\-\\s]\\s*(\\d{1,3})$").matchEntire(q)
        if (ayahRef != null) {
            val sNum = ayahRef.groupValues[1].toIntOrNull()
            val aNum = ayahRef.groupValues[2].toIntOrNull()
            val surah = sNum?.let { n -> surahs.firstOrNull { it.number == n } }
            if (surah != null && aNum != null && aNum in 1..surah.ayahCount) {
                return listOf(QuranSearchResult(surah = surah, targetAyah = aNum))
            }
            if (surah != null) {
                return listOf(QuranSearchResult(surah = surah, targetAyah = null))
            }
            return emptyList()
        }

        // Exact number or prefix number match
        q.toIntOrNull()?.let { num ->
            val exact = surahs.firstOrNull { it.number == num }
            val prefixed = surahs.filter { it.number.toString().startsWith(q) && it.number != num }
            return buildList {
                if (exact != null) add(QuranSearchResult(exact))
                prefixed.forEach { add(QuranSearchResult(it)) }
            }
        }

        val norm = normalizeSearchToken(q)
        return surahs.filter { s ->
            normalizeSearchToken(s.nameEn).contains(norm) ||
                normalizeSearchToken(s.aliases).contains(norm) ||
                s.nameAr.contains(q) ||
                stripArabicDiacritics(s.nameAr).contains(stripArabicDiacritics(q)) ||
                s.nameHi.contains(q) ||
                s.nameUr.contains(q)
        }.map { QuranSearchResult(it) }
    }

    private fun normalizeSearchToken(s: String): String =
        s.lowercase()
            .replace("-", "")
            .replace("'", "")
            .replace("`", "")
            .replace(" ", "")

    private fun stripArabicDiacritics(s: String): String =
        s.replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
            .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا").replace("ٱ", "ا")

    fun findPageForAyah(
        content: LoadedScriptureContent,
        surahNumber: Int,
        ayahNumber: Int?,
    ): Int {
        val chapterIdx = (surahNumber - 1).coerceIn(0, (content.chapters.size - 1).coerceAtLeast(0))
        val chapterStart = content.chapterStartPages.getOrElse(chapterIdx) { 0 }
        if (ayahNumber == null || ayahNumber <= 1) return chapterStart

        val markerRegex = Regex("(^|\\n)\\s*$ayahNumber\\.")
        for (i in chapterStart until content.pages.size) {
            val pg = content.pages[i]
            if (pg.chapterIndex > chapterIdx) break
            if (markerRegex.containsMatchIn(pg.text)) return i
        }
        return chapterStart
    }

    /** Returns the first ayah number visible on a Quran page, or 1 if none found. */
    fun extractFirstAyahOnPage(page: ScripturePage): Int {
        val m = Regex("(^|\\n)\\s*(\\d{1,3})\\.").find(page.text)
        return m?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 1
    }

    fun tafsirIndexPathForLanguage(languageCode: String?, bookId: String = "tazkirul_quran"): String {
        val book = runCatching { getCompanionBookById(bookId) }.getOrNull()
        val edPath = book?.editionFor(languageCode)?.indexAssetPath.orEmpty()
        return edPath.ifBlank { book?.indexAssetPath?.ifBlank { DEFAULT_TAFSIR_INDEX } ?: DEFAULT_TAFSIR_INDEX }
    }

    fun loadTafsirIndex(indexAssetPath: String = DEFAULT_TAFSIR_INDEX): Map<Int, List<TafsirLookupResult>> {
        synchronized(tafsirIndexCache) {
            tafsirIndexCache[indexAssetPath]?.let { return it }
        }
        val text = context.assets.open(indexAssetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(text)
        val map = HashMap<Int, List<TafsirLookupResult>>(114)
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val sNum = key.toIntOrNull() ?: continue
            val arr = root.optJSONArray(key) ?: continue
            val entries = ArrayList<TafsirLookupResult>(arr.length())
            for (i in 0 until arr.length()) {
                val r = arr.getJSONArray(i)
                entries.add(
                    TafsirLookupResult(
                        startAyah = r.getInt(0),
                        endAyah = r.getInt(1),
                        volumeNumber = r.getInt(2),
                        chapterIndex = r.getInt(3),
                        surah = sNum,
                    )
                )
            }
            map[sNum] = entries
        }
        synchronized(tafsirIndexCache) {
            tafsirIndexCache[indexAssetPath] = map
        }
        return map
    }

    fun lookupTafsirForAyah(
        surahNumber: Int,
        ayahNumber: Int,
        languageCode: String = "en",
        bookId: String = "tazkirul_quran",
    ): TafsirLookupResult? {
        val idxPath = tafsirIndexPathForLanguage(languageCode, bookId)
        val entries = runCatching { loadTafsirIndex(idxPath)[surahNumber] }.getOrNull() ?: return null
        return entries.firstOrNull { ayahNumber in it.startAyah..it.endAyah }
            ?: entries.firstOrNull()
    }

    suspend fun loadCompanionVolumeContent(
        book: CompanionBook,
        edition: CompanionEdition,
        volume: CompanionVolume,
    ): Result<LoadedScriptureContent> = withContext(Dispatchers.IO) {
        val cacheKey = "${book.bookId}::${edition.languageCode}::v${volume.volumeNumber}"
        synchronized(contentCache) {
            contentCache[cacheKey]?.let { return@withContext Result.success(it) }
        }
        runCatching {
            val rawBytes = readAssetMaybeGzip(volume.assetPath)
            val root = JSONObject(rawBytes.toString(Charsets.UTF_8))
            val docRtl = root.optBoolean("isRtl", edition.isRtl)
            val chArray = root.optJSONArray("chapters") ?: JSONArray()
            val chapters = ArrayList<ScriptureChapter>(chArray.length())
            val pages = ArrayList<ScripturePage>(chArray.length() * 4)
            val startPages = ArrayList<Int>(chArray.length())

            for (i in 0 until chArray.length()) {
                val obj = chArray.getJSONObject(i)
                val title = obj.optString("title").ifBlank { "Section ${i + 1}" }
                val isSub = obj.optBoolean("isSubchapter", false)
                val isRtl = if (obj.has("isRtl")) obj.optBoolean("isRtl", docRtl) else docRtl
                val body = obj.optString("body")
                chapters.add(ScriptureChapter(index = i, title = title, isSubchapter = isSub, isRtl = isRtl, body = body))
                startPages.add(pages.size)
                val chunks = paginateChapterBody(body, isRtl)
                chunks.forEachIndexed { chunkIdx, chunkText ->
                    pages.add(
                        ScripturePage(
                            pageIndex = pages.size,
                            chapterIndex = i,
                            chapterTitle = title,
                            isChapterStart = chunkIdx == 0,
                            isRtl = isRtl,
                            text = chunkText,
                        )
                    )
                }
            }
            val loaded = LoadedScriptureContent(
                scriptureId = "${book.bookId}_v${volume.volumeNumber}",
                languageCode = edition.languageCode,
                title = root.optString("title").ifBlank { "${book.title} — ${volume.title}" },
                author = root.optString("author").ifBlank { book.author },
                licenseName = root.optString("licenseName").ifBlank { edition.licenseName },
                attributionText = root.optString("attributionText").ifBlank { edition.attribution },
                sourceUrl = root.optString("sourceUrl").ifBlank { edition.sourceUrl },
                verseCount = root.optInt("verseCount", volume.sectionCount),
                chapters = chapters,
                pages = pages,
                chapterStartPages = startPages,
            )
            synchronized(contentCache) {
                contentCache[cacheKey] = loaded
            }
            loaded
        }
    }

    suspend fun loadEditionContent(
        category: ReligiousCategory,
        edition: ScriptureEdition,
    ): Result<LoadedScriptureContent> = withContext(Dispatchers.IO) {
        if (!edition.available || edition.assetPath.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException(
                    edition.unavailableReason.ifBlank { "This edition is not available offline." }
                )
            )
        }
        val cacheKey = "${category.scriptureId}::${edition.languageCode}"
        synchronized(contentCache) {
            contentCache[cacheKey]?.let { return@withContext Result.success(it) }
        }
        runCatching {
            val rawBytes = readAssetMaybeGzip(edition.assetPath)
            val root = JSONObject(rawBytes.toString(Charsets.UTF_8))
            val docRtl = root.optBoolean("isRtl", edition.isRtl)
            val chArray = root.optJSONArray("chapters") ?: JSONArray()
            val chapters = ArrayList<ScriptureChapter>(chArray.length())
            val pages = ArrayList<ScripturePage>(chArray.length() * 2)
            val startPages = ArrayList<Int>(chArray.length())

            for (i in 0 until chArray.length()) {
                val obj = chArray.getJSONObject(i)
                val title = obj.optString("title").ifBlank { "Chapter ${i + 1}" }
                val isSub = obj.optBoolean("isSubchapter", false)
                val isRtl = if (obj.has("isRtl")) obj.optBoolean("isRtl", docRtl) else docRtl
                val body = obj.optString("body")
                chapters.add(
                    ScriptureChapter(
                        index = i,
                        title = title,
                        isSubchapter = isSub,
                        isRtl = isRtl,
                        body = body,
                    )
                )
                startPages.add(pages.size)
                val chunks = paginateChapterBody(body, isRtl)
                chunks.forEachIndexed { chunkIdx, chunkText ->
                    pages.add(
                        ScripturePage(
                            pageIndex = pages.size,
                            chapterIndex = i,
                            chapterTitle = title,
                            isChapterStart = chunkIdx == 0,
                            isRtl = isRtl,
                            text = chunkText,
                        )
                    )
                }
            }

            if (pages.isEmpty()) {
                pages.add(
                    ScripturePage(
                        pageIndex = 0,
                        chapterIndex = 0,
                        chapterTitle = category.scriptureTitle,
                        isChapterStart = true,
                        isRtl = edition.isRtl,
                        text = "",
                    )
                )
                startPages.add(0)
            }

            val loaded = LoadedScriptureContent(
                scriptureId = category.scriptureId,
                languageCode = edition.languageCode,
                title = root.optString("title").ifBlank { edition.editionTitle },
                author = root.optString("author").ifBlank { edition.translatorOrEditor },
                licenseName = root.optString("licenseName").ifBlank { edition.licenseName },
                attributionText = root.optString("attributionText").ifBlank { edition.attribution },
                sourceUrl = root.optString("sourceUrl").ifBlank { edition.sourceUrl },
                verseCount = root.optInt("verseCount", edition.verseCount),
                chapters = chapters,
                pages = pages,
                chapterStartPages = startPages,
            )
            synchronized(contentCache) {
                contentCache[cacheKey] = loaded
            }
            loaded
        }
    }

    fun searchInScripture(
        content: LoadedScriptureContent,
        query: String,
        maxResults: Int = 80,
    ): List<ScriptureSearchHit> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return emptyList()
        val needle = trimmed.lowercase()
        val hits = ArrayList<ScriptureSearchHit>()
        for (page in content.pages) {
            val haystack = page.text
            val titleMatch = page.chapterTitle.lowercase().contains(needle)
            val bodyIdx = haystack.lowercase().indexOf(needle)
            if (bodyIdx >= 0 || titleMatch) {
                val snippet = if (bodyIdx >= 0) {
                    val start = (bodyIdx - 48).coerceAtLeast(0)
                    val end = (bodyIdx + trimmed.length + 72).coerceAtMost(haystack.length)
                    val prefix = if (start > 0) "…" else ""
                    val suffix = if (end < haystack.length) "…" else ""
                    prefix + haystack.substring(start, end).replace('\n', ' ').trim() + suffix
                } else {
                    haystack.take(110).replace('\n', ' ').trim()
                }
                hits.add(
                    ScriptureSearchHit(
                        chapterIndex = page.chapterIndex,
                        chapterTitle = page.chapterTitle,
                        pageIndex = page.pageIndex,
                        snippet = snippet,
                        isRtl = page.isRtl,
                    )
                )
                if (hits.size >= maxResults) break
            }
        }
        return hits
    }

    fun smartSearchScripture(
        content: LoadedScriptureContent,
        query: String,
    ): List<ScriptureNavHit> {
        val compBookId = companionBookIdForScripture(content.scriptureId)
        val surahs = if (content.scriptureId == "scripture_quran" || compBookId != null) {
            runCatching { loadSurahMetadata() }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val tafsirIdx = if (compBookId != null) {
            val idxPath = tafsirIndexPathForLanguage(content.languageCode, compBookId)
            runCatching { loadTafsirIndex(idxPath) }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        val tafsirVols = if (compBookId != null) {
            runCatching {
                getCompanionBookById(compBookId)?.editionFor(content.languageCode)?.volumes.orEmpty()
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        return ScriptureSearchCache.getOrBuild(
            content = content,
            surahs = surahs,
            tafsirIndex = tafsirIdx,
            tafsirVolumes = tafsirVols,
        ).search(query)
    }

    fun getScriptureSuggestions(
        content: LoadedScriptureContent,
        limit: Int = 25,
    ): List<ScriptureNavHit> {
        val compBookId = companionBookIdForScripture(content.scriptureId)
        val surahs = if (content.scriptureId == "scripture_quran" || compBookId != null) {
            runCatching { loadSurahMetadata() }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val tafsirIdx = if (compBookId != null) {
            val idxPath = tafsirIndexPathForLanguage(content.languageCode, compBookId)
            runCatching { loadTafsirIndex(idxPath) }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        val tafsirVols = if (compBookId != null) {
            runCatching {
                getCompanionBookById(compBookId)?.editionFor(content.languageCode)?.volumes.orEmpty()
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        return ScriptureSearchCache.getOrBuild(
            content = content,
            surahs = surahs,
            tafsirIndex = tafsirIdx,
            tafsirVolumes = tafsirVols,
        ).suggestions(limit)
    }

    suspend fun saveProgress(
        scriptureId: String,
        languageCode: String,
        pageIndex: Int,
        totalPages: Int,
        chapterIndex: Int,
        totalChapters: Int = 0,
        navigationMode: com.example.data.reader.ReadingNavigationMode = com.example.data.reader.ReadingNavigationMode.NORMAL_PAGE_SWIPE,
    ) {
        val now = System.currentTimeMillis()
        dao.upsertModeProgress(
            com.example.data.local.ReadingModeProgressEntity(
                contentType = "SCRIPTURE",
                contentId = scriptureId,
                languageCode = languageCode,
                navigationMode = navigationMode.name,
                pageIndex = pageIndex.coerceAtLeast(0),
                totalPages = totalPages.coerceAtLeast(0),
                chapterIndex = chapterIndex.coerceAtLeast(0),
                totalChapters = totalChapters.coerceAtLeast(0),
                lastReadAt = now,
            )
        )
        // Preserve existing scripture_progress table for Normal Page Swipe & existing summaries
        if (navigationMode == com.example.data.reader.ReadingNavigationMode.NORMAL_PAGE_SWIPE) {
            dao.upsertProgress(
                ScriptureProgressEntity(
                    scriptureId = scriptureId,
                    languageCode = languageCode,
                    lastPage = pageIndex.coerceAtLeast(0),
                    totalPages = totalPages.coerceAtLeast(0),
                    lastChapterIndex = chapterIndex.coerceAtLeast(0),
                    lastReadAt = now,
                )
            )
        }
    }

    suspend fun toggleBookmark(
        scriptureId: String,
        languageCode: String,
        pageIndex: Int,
        chapterIndex: Int,
        chapterTitle: String,
        snippet: String,
        currentlyBookmarked: Boolean,
        navigationMode: com.example.data.reader.ReadingNavigationMode = com.example.data.reader.ReadingNavigationMode.NORMAL_PAGE_SWIPE,
    ) {
        if (currentlyBookmarked) {
            dao.deleteBookmarkAtPageForMode(scriptureId, languageCode, pageIndex, navigationMode.name)
        } else {
            dao.insertBookmark(
                ScriptureBookmarkEntity(
                    scriptureId = scriptureId,
                    languageCode = languageCode,
                    pageIndex = pageIndex,
                    chapterIndex = chapterIndex,
                    chapterTitle = chapterTitle,
                    snippet = snippet.take(140).replace('\n', ' ').trim(),
                    navigationMode = navigationMode.name,
                    createdAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun deleteBookmarkById(id: Long) = dao.deleteBookmarkById(id)

    suspend fun setSavedInLibrary(scriptureId: String, saved: Boolean) {
        val current = dao.getPreference(scriptureId) ?: ScripturePreferenceEntity(scriptureId = scriptureId)
        dao.upsertPreference(current.copy(isSavedInLibrary = saved))
    }

    suspend fun setFavorite(scriptureId: String, favorite: Boolean) {
        val current = dao.getPreference(scriptureId) ?: ScripturePreferenceEntity(scriptureId = scriptureId)
        dao.upsertPreference(current.copy(isFavorite = favorite))
    }

    suspend fun setPreferredLanguage(scriptureId: String, languageCode: String) {
        val current = dao.getPreference(scriptureId) ?: ScripturePreferenceEntity(scriptureId = scriptureId)
        dao.upsertPreference(current.copy(preferredLanguageCode = languageCode))
    }

    private fun readAssetMaybeGzip(assetPath: String): ByteArray {
        return context.assets.open(assetPath).use { raw ->
            val buffered = BufferedInputStream(raw)
            buffered.mark(2)
            val b0 = buffered.read()
            val b1 = buffered.read()
            buffered.reset()
            val isGzip = (b0 == 0x1f && b1 == 0x8b)
            val source = if (isGzip) GZIPInputStream(buffered) else buffered
            source.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }
    }

    private fun paginateChapterBody(body: String, isRtl: Boolean): List<String> {
        val clean = body.trim()
        if (clean.isEmpty()) return listOf("")
        // Slightly more compact char limit for RTL scripts (Arabic/Hebrew vowel marks add visual height)
        val maxCharsPerPage = if (isRtl) 980 else 1180
        val paragraphs = clean.split(Regex("\n{2,}"))
        val pages = ArrayList<String>()
        val current = StringBuilder()

        for (para in paragraphs) {
            val trimmedPara = para.trim()
            if (trimmedPara.isEmpty()) continue
            if (current.isEmpty()) {
                if (trimmedPara.length <= maxCharsPerPage) {
                    current.append(trimmedPara)
                } else {
                    splitLongParagraph(trimmedPara, maxCharsPerPage, pages)
                }
            } else if (current.length + 2 + trimmedPara.length <= maxCharsPerPage) {
                current.append("\n\n").append(trimmedPara)
            } else {
                pages.add(current.toString())
                current.clear()
                if (trimmedPara.length <= maxCharsPerPage) {
                    current.append(trimmedPara)
                } else {
                    splitLongParagraph(trimmedPara, maxCharsPerPage, pages)
                }
            }
        }
        if (current.isNotEmpty()) {
            pages.add(current.toString())
        }
        return if (pages.isEmpty()) listOf(clean) else pages
    }

    private fun splitLongParagraph(text: String, maxChars: Int, out: MutableList<String>) {
        var idx = 0
        while (idx < text.length) {
            val hardEnd = (idx + maxChars).coerceAtMost(text.length)
            var end = hardEnd
            if (hardEnd < text.length) {
                val breakIdx = text.lastIndexOf(' ', hardEnd)
                if (breakIdx > idx + maxChars / 2) {
                    end = breakIdx
                }
            }
            out.add(text.substring(idx, end).trim())
            idx = end
            while (idx < text.length && text[idx].isWhitespace()) idx++
        }
    }

    private fun parseCategoryArray(catArray: JSONArray): List<ReligiousCategory> {
        val categories = ArrayList<ReligiousCategory>(catArray.length())
        for (i in 0 until catArray.length()) {
            val c = catArray.getJSONObject(i)
            val edArray = c.optJSONArray("editions") ?: JSONArray()
            val editions = ArrayList<ScriptureEdition>(edArray.length())
            for (j in 0 until edArray.length()) {
                val e = edArray.getJSONObject(j)
                editions.add(
                    ScriptureEdition(
                        languageCode = e.optString("languageCode"),
                        displayLabel = e.optString("displayLabel"),
                        shortLabel = e.optString("shortLabel"),
                        editionTitle = e.optString("editionTitle"),
                        available = e.optBoolean("available", false),
                        isRtl = e.optBoolean("isRtl", false),
                        isOriginal = e.optBoolean("isOriginal", false),
                        translatorOrEditor = e.optString("translatorOrEditor"),
                        licenseName = e.optString("licenseName"),
                        attribution = e.optString("attribution"),
                        sourceUrl = e.optString("sourceUrl"),
                        unavailableReason = e.optString("unavailableReason"),
                        assetPath = e.optString("assetPath"),
                        sizeBytes = e.optLong("sizeBytes", 0L),
                        sha256 = e.optString("sha256"),
                        chapterCount = e.optInt("chapterCount", 0),
                        verseCount = e.optInt("verseCount", 0),
                    )
                )
            }
            categories.add(
                ReligiousCategory(
                    religionId = c.optString("religionId"),
                    name = c.optString("name"),
                    subtitle = c.optString("subtitle"),
                    scriptureId = c.optString("scriptureId"),
                    scriptureTitle = c.optString("scriptureTitle"),
                    originalTitle = c.optString("originalTitle"),
                    originalLanguageLabel = c.optString("originalLanguageLabel"),
                    coverDrawable = c.optString("coverDrawable"),
                    accentColorHex = c.optString("accentColorHex", "#16335B"),
                    secondaryColorHex = c.optString("secondaryColorHex", "#C9A24B"),
                    summary = c.optString("summary"),
                    editions = editions,
                )
            )
        }
        return categories
    }

    private fun parseManifest(jsonText: String): ReligiousManifest {
        val root = JSONObject(jsonText)
        val categories = parseCategoryArray(root.optJSONArray("categories") ?: JSONArray())
        val additionalScriptures = parseCategoryArray(root.optJSONArray("additionalScriptures") ?: JSONArray())
        val compArray = root.optJSONArray("companionBooks") ?: JSONArray()
        val companionBooks = ArrayList<CompanionBook>(compArray.length())
        for (i in 0 until compArray.length()) {
            val cb = compArray.getJSONObject(i)
            val edArr = cb.optJSONArray("editions") ?: JSONArray()
            val cEditions = ArrayList<CompanionEdition>(edArr.length())
            for (j in 0 until edArr.length()) {
                val e = edArr.getJSONObject(j)
                val vArr = e.optJSONArray("volumes") ?: JSONArray()
                val vols = ArrayList<CompanionVolume>(vArr.length())
                for (k in 0 until vArr.length()) {
                    val v = vArr.getJSONObject(k)
                    vols.add(
                        CompanionVolume(
                            volumeNumber = v.optInt("volumeNumber"),
                            title = v.optString("title"),
                            arabicTitle = v.optString("arabicTitle"),
                            surahStart = v.optInt("surahStart"),
                            surahEnd = v.optInt("surahEnd"),
                            sectionCount = v.optInt("sectionCount"),
                            assetPath = v.optString("assetPath"),
                            sizeBytes = v.optLong("sizeBytes", 0L),
                            sha256 = v.optString("sha256"),
                        )
                    )
                }
                cEditions.add(
                    CompanionEdition(
                        languageCode = e.optString("languageCode"),
                        displayLabel = e.optString("displayLabel"),
                        shortLabel = e.optString("shortLabel"),
                        editionTitle = e.optString("editionTitle"),
                        indexAssetPath = e.optString("indexAssetPath"),
                        available = e.optBoolean("available", false),
                        isRtl = e.optBoolean("isRtl", false),
                        isOriginal = e.optBoolean("isOriginal", false),
                        translatorOrEditor = e.optString("translatorOrEditor"),
                        licenseName = e.optString("licenseName"),
                        attribution = e.optString("attribution"),
                        sourceUrl = e.optString("sourceUrl"),
                        unavailableReason = e.optString("unavailableReason"),
                        volumeCount = e.optInt("volumeCount", vols.size),
                        sectionCount = e.optInt("sectionCount", 0),
                        sizeBytes = e.optLong("sizeBytes", 0L),
                        volumes = vols,
                    )
                )
            }
            companionBooks.add(
                CompanionBook(
                    religionId = cb.optString("religionId"),
                    bookId = cb.optString("bookId"),
                    title = cb.optString("title"),
                    arabicTitle = cb.optString("arabicTitle"),
                    author = cb.optString("author"),
                    description = cb.optString("description"),
                    indexAssetPath = cb.optString("indexAssetPath"),
                    editions = cEditions,
                )
            )
        }
        return ReligiousManifest(
            schemaVersion = root.optInt("schemaVersion", 1),
            totalAssetBytes = root.optLong("totalAssetBytes", 0L),
            categories = categories,
            companionBooks = companionBooks,
            additionalScriptures = additionalScriptures,
        )
    }

    companion object {
        const val MANIFEST_PATH = "religious_manifest.json"
        const val SURAH_META_PATH = "religious/surah_metadata.json"
        const val DEFAULT_TAFSIR_INDEX = "religious/tafsir/tazkirul_quran_en_index.json"
    }
}
