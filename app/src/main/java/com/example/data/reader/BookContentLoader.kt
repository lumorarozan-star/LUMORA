package com.example.data.reader

import android.content.Context
import android.os.Build
import android.text.Html
import com.example.data.local.BookEntity
import com.example.data.local.BookLanguage
import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterFormat
import org.json.JSONObject
import org.tukaani.xz.XZInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream

data class ReaderChapter(
    val index: Int,
    val title: String,
    val startPageIndex: Int,
    val isSubchapter: Boolean = false,
)

data class ReaderPage(
    val chapterTitle: String,
    val text: String,
    val isHtml: Boolean = false,
    val rawHtml: String? = null,
)

data class LoadedBookContent(
    val title: String,
    val sourceBadge: String,
    val isCompleteBook: Boolean,
    val isPdf: Boolean = false,
    val pdfFilePath: String? = null,
    val chapters: List<ReaderChapter>,
    val pages: List<ReaderPage>,
    val language: BookLanguage = BookLanguage.ENGLISH,
)

data class AssetTocItem(
    val index: Int,
    val title: String,
    val isSubchapter: Boolean,
)

object BookContentLoader {

    private const val CHARS_PER_PAGE = 1450

    /**
     * Hybrid offline-first content loader for LUMORA:
     * 1) Local PDF file (imported by Admin) -> native PdfRenderer
     * 2) Structured Room chapters & subchapters (admin-authored / edited / imported)
     * 3) Pre-bundled gzipped JSON complete book asset in app/src/main/assets/books/<id>.lbook
     * 4) Attached local TXT/EPUB/HTML fallback if present on disk
     * 5) Honest unavailable notice — NEVER fabricates missing chapters or pretends a book is complete!
     */
    fun loadBook(
        book: BookEntity,
        dbChapters: List<ChapterEntity>,
        context: Context? = null,
        language: BookLanguage = BookLanguage.ENGLISH,
    ): LoadedBookContent {
        // Hinglish edition loads ONLY a genuine complete Hinglish .lbook archive — never fakes or silently substitutes English!
        if (language == BookLanguage.HINGLISH) {
            val hiPath = book.hinglishAssetPath
            if (context != null && !hiPath.isNullOrBlank()) {
                val hiChapters = runCatching { loadAssetChapters(context, book.id, hiPath) }
                    .getOrDefault(emptyList())
                if (hiChapters.isNotEmpty()) {
                    return buildFromChapters(book, hiChapters, BookLanguage.HINGLISH)
                }
            }
            return buildHinglishUnavailableNotice(book)
        }

        val localPath = book.localFilePath
        if (book.localFileFormat?.equals("PDF", ignoreCase = true) == true && !localPath.isNullOrBlank()) {
            val file = File(localPath)
            if (file.exists() && file.length() > 0L) {
                return LoadedBookContent(
                    title = book.title,
                    sourceBadge = "PDF",
                    isCompleteBook = true,
                    isPdf = true,
                    pdfFilePath = file.absolutePath,
                    chapters = listOf(ReaderChapter(0, "PDF Document", 0)),
                    pages = emptyList(),
                    language = BookLanguage.ENGLISH,
                )
            }
        }

        if (dbChapters.isNotEmpty()) {
            return buildFromChapters(book, dbChapters, BookLanguage.ENGLISH)
        }

        val assetPath = book.assetPath
        if (context != null && !assetPath.isNullOrBlank()) {
            val assetChapters = runCatching { loadAssetChapters(context, book.id, assetPath) }
                .getOrDefault(emptyList())
            if (assetChapters.isNotEmpty()) {
                return buildFromChapters(book, assetChapters, BookLanguage.ENGLISH)
            }
        }

        if (!localPath.isNullOrBlank()) {
            val file = File(localPath)
            if (file.exists() && file.length() > 0L) {
                val parsed = when (book.localFileFormat?.uppercase()) {
                    "EPUB" -> runCatching { parseEpubToChapters(book.id, file) }.getOrDefault(emptyList())
                    "HTML", "HTM" -> runCatching { parseHtmlToChapters(book.id, book.title, file.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
                    else -> runCatching { parsePlainTextToChapters(book.id, file.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
                }
                if (parsed.isNotEmpty()) {
                    return buildFromChapters(book, parsed, BookLanguage.ENGLISH)
                }
            }
        }

        return buildContentUnavailableNotice(book)
    }

    /**
     * Detects XZ/LZMA2 (FD 37 7A 58 5A 00) or GZIP (1F 8B) magic bytes on an input stream and
     * returns the corresponding decompressing stream, falling back to the raw stream otherwise.
     */
    fun openCompressedStream(raw: InputStream): InputStream {
        val buffered = BufferedInputStream(raw, 16 * 1024)
        buffered.mark(6)
        val header = ByteArray(6)
        var filled = 0
        while (filled < header.size) {
            val n = buffered.read(header, filled, header.size - filled)
            if (n <= 0) break
            filled += n
        }
        buffered.reset()
        val isXz = filled >= 6 &&
            (header[0].toInt() and 0xFF) == 0xFD &&
            (header[1].toInt() and 0xFF) == 0x37 &&
            (header[2].toInt() and 0xFF) == 0x7A &&
            (header[3].toInt() and 0xFF) == 0x58 &&
            (header[4].toInt() and 0xFF) == 0x5A &&
            (header[5].toInt() and 0xFF) == 0x00
        if (isXz) {
            return XZInputStream(buffered)
        }
        val isGzip = filled >= 2 &&
            (header[0].toInt() and 0xFF) == 0x1F &&
            (header[1].toInt() and 0xFF) == 0x8B
        return if (isGzip) GZIPInputStream(buffered, 16 * 1024) else buffered
    }

    /**
     * Reads complete chapters from a bundled .lbook (XZ/LZMA2 or gzipped JSON) or plain .json book asset offline.
     * Detects magic bytes rather than relying solely on file extension.
     */
    fun loadAssetChapters(context: Context, bookId: String, assetPath: String): List<ChapterEntity> {
        val rawJson = context.assets.open(assetPath).use { raw ->
            openCompressedStream(raw).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        val json = JSONObject(rawJson)
        val arr = json.optJSONArray("chapters") ?: return emptyList()
        val out = ArrayList<ChapterEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val ch = arr.getJSONObject(i)
            val isSub = ch.optBoolean("isSubchapter", false)
            val fmt = if (ch.optString("format").equals("HTML", ignoreCase = true)) {
                ChapterFormat.HTML.name
            } else {
                ChapterFormat.PLAIN_TEXT.name
            }
            out.add(
                ChapterEntity(
                    id = (i + 1).toLong(),
                    bookId = bookId,
                    title = ch.optString("title", "Chapter ${i + 1}"),
                    parentChapterId = if (isSub) -1L else null,
                    orderIndex = i,
                    contentFormat = fmt,
                    body = ch.optString("body", "")
                )
            )
        }
        return out
    }

    /**
     * Extracts lightweight Table of Contents entries from a bundled book asset without holding body text.
     */
    fun loadAssetToc(context: Context, assetPath: String): List<AssetTocItem> {
        return runCatching {
            val chapters = loadAssetChapters(context, "", assetPath)
            chapters.mapIndexed { idx, ch ->
                AssetTocItem(index = idx, title = ch.title, isSubchapter = ch.isSubchapter)
            }
        }.getOrDefault(emptyList())
    }

    private fun buildFromChapters(
        book: BookEntity,
        chapters: List<ChapterEntity>,
        language: BookLanguage = BookLanguage.ENGLISH,
    ): LoadedBookContent {
        val ordered = chapters.sortedWith(compareBy<ChapterEntity> { it.orderIndex }.thenBy { it.id })
        val readerChapters = mutableListOf<ReaderChapter>()
        val readerPages = mutableListOf<ReaderPage>()

        ordered.forEach { chapter ->
            val startPage = readerPages.size
            readerChapters.add(
                ReaderChapter(
                    index = readerChapters.size,
                    title = chapter.title,
                    startPageIndex = startPage,
                    isSubchapter = chapter.isSubchapter
                )
            )
            val isHtml = chapter.format == ChapterFormat.HTML
            val plainBody = if (isHtml) htmlToReadableText(chapter.body) else chapter.body.trim()
            if (plainBody.isBlank()) {
                readerPages.add(ReaderPage(chapter.title, "(Empty chapter)", isHtml = false))
            } else if (isHtml && chapter.body.length <= CHARS_PER_PAGE * 2) {
                readerPages.add(
                    ReaderPage(
                        chapterTitle = chapter.title,
                        text = plainBody,
                        isHtml = true,
                        rawHtml = chapter.body
                    )
                )
            } else {
                paginateText(plainBody).forEach { chunk ->
                    readerPages.add(ReaderPage(chapter.title, chunk, isHtml = false))
                }
            }
        }

        return LoadedBookContent(
            title = book.title,
            sourceBadge = "",
            isCompleteBook = true,
            chapters = readerChapters,
            pages = readerPages,
            language = language,
        )
    }

    private fun buildHinglishUnavailableNotice(book: BookEntity): LoadedBookContent {
        val translationNote = when {
            book.copyrightStatus.contains("Public Domain", ignoreCase = true) ->
                "${book.licenseName} — translation aur redistribution allowed hai."
            book.licenseName.contains("BY-NC-SA", ignoreCase = true) ->
                "${book.licenseName} — attribution ke saath non-commercial ShareAlike translation allowed hai."
            book.licenseName.contains("BY-NC", ignoreCase = true) ->
                "${book.licenseName} — attribution ke saath non-commercial translation allowed hai."
            book.licenseName.contains("BY-SA", ignoreCase = true) ->
                "${book.licenseName} — attribution aur ShareAlike ke saath translation allowed hai."
            else ->
                "${book.licenseName} — attribution ke saath translation allowed hai."
        }
        val text = buildString {
            appendLine(book.title)
            appendLine("By ${book.author}")
            appendLine()
            appendLine("Hinglish translation not available yet")
            appendLine()
            appendLine("Is book ka poora (complete) Roman Hindi / Hinglish translation abhi bundled nahi hai. LUMORA kabhi bhi summary ya adhoore paragraphs ko poori book ke naam par nahi dikhata.")
            appendLine()
            appendLine("English edition poori tarah ready hai — upar EN button tap karke English edition padh sakte hain. Aapki English aur Hinglish reading progress alag-alag save hoti hai.")
            appendLine()
            appendLine("Translation & Licence Status")
            appendLine(translationNote)
            if (book.attributionText.isNotBlank()) {
                appendLine()
                appendLine("Attribution: ${book.attributionText}")
            }
        }.trim()

        return LoadedBookContent(
            title = book.title,
            sourceBadge = "",
            isCompleteBook = false,
            chapters = listOf(ReaderChapter(0, "Hinglish Edition Status", 0)),
            pages = listOf(ReaderPage("Hinglish Edition Status", text)),
            language = BookLanguage.HINGLISH,
        )
    }

    private fun buildContentUnavailableNotice(book: BookEntity): LoadedBookContent {
        val text = buildString {
            appendLine(book.title)
            if (book.subtitle.isNotBlank()) appendLine(book.subtitle)
            appendLine("By ${book.author}")
            appendLine()
            appendLine("CONTENT NOT YET LOADED")
            appendLine()
            appendLine("The full readable text for this title has not yet been added by the administrator.")
            appendLine()
            appendLine("Title Summary")
            appendLine(book.description)
            appendLine()
            appendLine("Licence & Attribution")
            appendLine("Licence: ${book.licenseName}")
            appendLine("Status: ${book.copyrightStatus}")
            appendLine(book.licenseSummary)
            if (book.attributionText.isNotBlank()) {
                appendLine()
                appendLine("Attribution: ${book.attributionText}")
            }
        }.trim()

        return LoadedBookContent(
            title = book.title,
            sourceBadge = "",
            isCompleteBook = false,
            chapters = listOf(ReaderChapter(0, "Content Status & Attribution", 0)),
            pages = listOf(ReaderPage("Content Status & Attribution", text)),
            language = BookLanguage.ENGLISH,
        )
    }

    fun htmlToReadableText(html: String): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT).toString()
        } else {
            stripHtmlRegex(html)
        }.replace(Regex("\n{3,}"), "\n\n").trim()
    }

    private fun paginateText(text: String): List<String> {
        val clean = text.replace("\r\n", "\n").trim()
        if (clean.length <= CHARS_PER_PAGE) return listOf(clean)
        val out = mutableListOf<String>()
        var offset = 0
        while (offset < clean.length) {
            val hardEnd = (offset + CHARS_PER_PAGE).coerceAtMost(clean.length)
            val end = if (hardEnd < clean.length) {
                val paraBreak = clean.lastIndexOf("\n\n", hardEnd)
                val lineBreak = clean.lastIndexOf('\n', hardEnd)
                val spaceBreak = clean.lastIndexOf(' ', hardEnd)
                when {
                    paraBreak > offset + CHARS_PER_PAGE / 2 -> paraBreak + 2
                    lineBreak > offset + CHARS_PER_PAGE / 2 -> lineBreak + 1
                    spaceBreak > offset + CHARS_PER_PAGE / 2 -> spaceBreak + 1
                    else -> hardEnd
                }
            } else hardEnd
            val slice = clean.substring(offset, end).trim()
            if (slice.isNotEmpty()) out.add(slice)
            offset = end
        }
        return if (out.isEmpty()) listOf(clean) else out
    }

    /**
     * Converts a plain-text book (including Project Gutenberg files) into structured ChapterEntity rows.
     */
    fun parsePlainTextToChapters(bookId: String, rawText: String): List<ChapterEntity> {
        var text = rawText
        val startMarker = Regex("\\*\\*\\*\\s*START OF (THE|THIS) PROJECT GUTENBERG[^*]+\\*\\*\\*", RegexOption.IGNORE_CASE)
        val endMarker = Regex("\\*\\*\\*\\s*END OF (THE|THIS) PROJECT GUTENBERG[^*]+\\*\\*\\*", RegexOption.IGNORE_CASE)
        startMarker.find(text)?.let { text = text.substring(it.range.last + 1) }
        endMarker.find(text)?.let { text = text.substring(0, it.range.first) }

        val normalized = text.replace("\r\n", "\n").replace(Regex("\n{3,}"), "\n\n").trim()
        if (normalized.isBlank()) return emptyList()

        val headingRegex = Regex("^(CHAPTER|BOOK|PART|SECTION|ESSAY|LETTER|VOLUME)\\s+[IVXLCDM0-9]+[.:\\-\\s]*.*$", RegexOption.IGNORE_CASE)
        val chapters = mutableListOf<ChapterEntity>()
        var currentTitle = "Introduction"
        val currentBody = StringBuilder()

        fun flushChapter() {
            val bodyStr = currentBody.toString().trim()
            if (bodyStr.length >= 20) {
                chapters.add(
                    ChapterEntity(
                        bookId = bookId,
                        title = currentTitle.take(80),
                        orderIndex = chapters.size,
                        contentFormat = ChapterFormat.PLAIN_TEXT.name,
                        body = bodyStr
                    )
                )
            }
            currentBody.clear()
        }

        for (para in normalized.split("\n\n")) {
            val trimmed = para.trim()
            if (trimmed.isEmpty()) continue
            val firstLine = trimmed.lineSequence().first().trim()
            if (firstLine.length in 4..80 && headingRegex.matches(firstLine) && chapters.size < 160) {
                flushChapter()
                currentTitle = firstLine
                val remainder = trimmed.substringAfter(firstLine).trim()
                if (remainder.isNotEmpty()) currentBody.append(remainder)
            } else {
                if (currentBody.isNotEmpty()) currentBody.append("\n\n")
                currentBody.append(trimmed)
            }
        }
        flushChapter()

        if (chapters.isEmpty()) {
            return listOf(
                ChapterEntity(
                    bookId = bookId,
                    title = "Complete Text",
                    orderIndex = 0,
                    contentFormat = ChapterFormat.PLAIN_TEXT.name,
                    body = normalized
                )
            )
        }
        return chapters
    }

    /**
     * Converts an HTML document into structured HTML ChapterEntity rows by heading boundaries.
     */
    fun parseHtmlToChapters(bookId: String, defaultTitle: String, rawHtml: String): List<ChapterEntity> {
        val bodyMatch = Regex("<body[^>]*>(.*)</body>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(rawHtml)
        val body = bodyMatch?.groupValues?.getOrNull(1) ?: rawHtml
        val clean = body
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .trim()
        if (clean.isBlank()) return emptyList()

        val parts = clean.split(Regex("(?=<h[12][^>]*>)", RegexOption.IGNORE_CASE))
        val chapters = mutableListOf<ChapterEntity>()
        parts.forEach { part ->
            val trimmed = part.trim()
            if (stripHtmlRegex(trimmed).length < 15) return@forEach
            val hMatch = Regex("<h[12][^>]*>(.*?)</h[12]>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(trimmed)
            val title = hMatch?.groupValues?.getOrNull(1)?.let(::stripHtmlRegex)?.trim()
                ?.takeIf { it.isNotBlank() } ?: "$defaultTitle — Part ${chapters.size + 1}"
            chapters.add(
                ChapterEntity(
                    bookId = bookId,
                    title = title.take(80),
                    orderIndex = chapters.size,
                    contentFormat = ChapterFormat.HTML.name,
                    body = trimmed
                )
            )
        }
        return if (chapters.isNotEmpty()) chapters else listOf(
            ChapterEntity(
                bookId = bookId,
                title = defaultTitle.take(80),
                orderIndex = 0,
                contentFormat = ChapterFormat.HTML.name,
                body = clean
            )
        )
    }

    /**
     * Extracts XHTML/HTML chapters from an imported legal EPUB archive directly into Room ChapterEntity rows.
     */
    fun parseEpubToChapters(bookId: String, file: File): List<ChapterEntity> {
        val rawEntries = mutableListOf<Pair<String, String>>()
        file.inputStream().use { fis ->
            extractEpubHtmlEntries(fis, rawEntries)
        }
        if (rawEntries.isEmpty()) return emptyList()
        rawEntries.sortBy { it.first }
        val chapters = mutableListOf<ChapterEntity>()
        for ((name, html) in rawEntries.take(150)) {
            val headingMatch = Regex("<(h1|h2|title)[^>]*>(.*?)</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(html)
            val heading = headingMatch?.groupValues?.getOrNull(2)?.let(::stripHtmlRegex)?.trim().orEmpty()
                .ifBlank { name.substringAfterLast('/').substringBeforeLast('.').replace('_', ' ').replace('-', ' ') }

            val bodyMatch = Regex("<body[^>]*>(.*)</body>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(html)
            val bodyHtml = (bodyMatch?.groupValues?.getOrNull(1) ?: html)
                .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
                .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
                .trim()
            if (stripHtmlRegex(bodyHtml).length < 40) continue
            chapters.add(
                ChapterEntity(
                    bookId = bookId,
                    title = heading.ifBlank { "Chapter ${chapters.size + 1}" }.take(80),
                    orderIndex = chapters.size,
                    contentFormat = ChapterFormat.HTML.name,
                    body = bodyHtml
                )
            )
        }
        return chapters
    }

    private fun extractEpubHtmlEntries(inputStream: InputStream, out: MutableList<Pair<String, String>>) {
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val lower = entry.name.lowercase()
                if (!entry.isDirectory &&
                    (lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm")) &&
                    !lower.contains("nav") && !lower.contains("toc")
                ) {
                    val content = zis.bufferedReader(Charsets.UTF_8).readText()
                    out.add(entry.name to content)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    private fun stripHtmlRegex(html: String): String {
        return html
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("</?(p|div|br|h[1-6]|li|tr|blockquote)[^>]*>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&rsquo;", "’")
            .replace("&lsquo;", "‘")
            .replace("&rdquo;", "”")
            .replace("&ldquo;", "“")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace(Regex("[ \t]+"), " ")
            .replace(Regex("\n\\s+"), "\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }
}
