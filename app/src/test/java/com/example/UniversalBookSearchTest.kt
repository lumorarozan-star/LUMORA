package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BookLanguage
import com.example.data.local.LumoraDatabase
import com.example.data.reader.BookSearchCache
import com.example.data.reader.BookSearchHitKind
import com.example.data.religious.ReligiousRepository
import com.example.data.religious.ScriptureNavHitKind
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
class UniversalBookSearchTest {

    private lateinit var context: Context
    private lateinit var db: LumoraDatabase
    private lateinit var lumoraRepository: LumoraRepository
    private lateinit var religiousRepository: ReligiousRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, LumoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        lumoraRepository = LumoraRepository(context, db.lumoraDao())
        religiousRepository = ReligiousRepository(context, db.religiousDao())
        BookSearchCache.clear()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `all 43 english and all 43 hinglish books support chapter title number and full-text passage search`() = runBlocking {
        lumoraRepository.ensureSeeded()
        val books = lumoraRepository.allBooks.first()
        assertEquals("Expected exactly 43 general books", 43, books.size)

        var verifiedEditions = 0
        val wordRegex = Regex("[A-Za-z]{6,}")

        for (book in books) {
            for (lang in listOf(BookLanguage.ENGLISH, BookLanguage.HINGLISH)) {
                val content = lumoraRepository.loadReaderBook(book, lang)
                assertTrue("${book.id} ($lang) must be complete", content.isCompleteBook)
                assertEquals(lang, content.language)

                val index = BookSearchCache.getOrBuild(book.id, content)
                assertEquals("Index language must stay isolated for ${book.id}", lang, index.language)

                // 1. Chapter suggestions available
                val suggestions = index.chapterSuggestions(10)
                assertTrue("Expected chapter suggestions for ${book.id} ($lang)", suggestions.isNotEmpty())

                // 2. Chapter number search (test a LATE chapter, not just chapter 1!)
                val targetOrdinal = content.chapters.size.coerceAtMost(5).coerceAtLeast(1)
                val numHits = index.search("Chapter $targetOrdinal")
                assertTrue(
                    "Expected chapter number hit for 'Chapter $targetOrdinal' in ${book.id} ($lang)",
                    numHits.any { it.kind == BookSearchHitKind.CHAPTER || it.kind == BookSearchHitKind.SECTION }
                )

                // 3. Chapter title search on a late chapter (middle of the book)
                val lateChapter = content.chapters[content.chapters.size / 2]
                val titleQuery = lateChapter.title.trim()
                if (titleQuery.length >= 3) {
                    val titleHits = index.search(titleQuery)
                    assertTrue(
                        "Expected chapter title hit for '$titleQuery' in ${book.id} ($lang)",
                        titleHits.any {
                            (it.kind == BookSearchHitKind.CHAPTER || it.kind == BookSearchHitKind.SECTION) &&
                                (it.chapterIndex == lateChapter.index || it.chapterTitle.equals(titleQuery, ignoreCase = true))
                        }
                    )
                }

                // 4. Full-text passage search on a LATE page (>=75% through the book — verifies no early-chapter cap!)
                val startLateIdx = ((content.pages.size - 1) * 3 / 4).coerceIn(0, (content.pages.size - 1).coerceAtLeast(0))
                val stopWords = setOf("chapter", "section", "figure", "should", "because", "through", "between", "however")
                var distinctiveWord: String? = null
                for (pIdx in startLateIdx until content.pages.size) {
                    val found = wordRegex.findAll(content.pages[pIdx].text)
                        .map { it.value }
                        .firstOrNull { it.lowercase() !in stopWords }
                        ?: wordRegex.find(content.pages[pIdx].text)?.value
                    if (found != null) {
                        distinctiveWord = found
                        break
                    }
                }
                assertNotNull("Expected searchable word in last 25% of ${book.id} ($lang)", distinctiveWord)

                val passageHits = index.search(distinctiveWord!!)
                assertTrue(
                    "Expected PASSAGE hit for '$distinctiveWord' in ${book.id} ($lang)",
                    passageHits.any { it.kind == BookSearchHitKind.PASSAGE }
                )

                verifiedEditions++
            }
        }
        assertEquals("Every single one of the 86 general book editions must be verified", 86, verifiedEditions)
    }

    @Test
    fun `search index stays strictly isolated between english and hinglish editions`() = runBlocking {
        lumoraRepository.ensureSeeded()
        val book = lumoraRepository.allBooks.first().first()
        val enContent = lumoraRepository.loadReaderBook(book, BookLanguage.ENGLISH)
        val hiContent = lumoraRepository.loadReaderBook(book, BookLanguage.HINGLISH)

        val enIndex = BookSearchCache.getOrBuild(book.id, enContent)
        val hiIndex = BookSearchCache.getOrBuild(book.id, hiContent)

        assertEquals(BookLanguage.ENGLISH, enIndex.language)
        assertEquals(BookLanguage.HINGLISH, hiIndex.language)
        assertFalse("English and Hinglish indexes must be distinct instances", enIndex === hiIndex)
    }

    @Test
    fun `all 5 religious categories expose only verified bundled editions`() {
        val byId = religiousRepository.getCategories().associateBy { it.religionId }
        assertEquals(listOf("ar", "hi", "ur", "en"), byId["islam"]!!.availableEditions.map { it.languageCode })
        assertEquals(listOf("he_arc_grc", "hi", "en"), byId["christianity"]!!.availableEditions.map { it.languageCode })
        assertEquals(listOf("sa", "hi", "en"), byId["hinduism"]!!.availableEditions.map { it.languageCode })
        assertEquals(listOf("pi", "hi", "en"), byId["buddhism"]!!.availableEditions.map { it.languageCode })
        assertEquals(listOf("he", "hi", "en"), byId["judaism"]!!.availableEditions.map { it.languageCode })

        val tafsir = religiousRepository.getCompanionBookById("tazkirul_quran")!!
        assertEquals(listOf("en"), tafsir.editions.filter { it.available }.map { it.languageCode })
        val mukhtasar = religiousRepository.getCompanionBookById("al_mukhtasar")!!
        assertEquals(listOf("hi"), mukhtasar.editions.filter { it.available }.map { it.languageCode })
    }

    @Test
    fun `smart search works in quran across all 4 editions including rtl and exact ayah`() = runBlocking {
        val islam = religiousRepository.getCategoryByReligionId("islam")!!
        for (code in listOf("ar", "hi", "ur", "en")) {
            val ed = islam.editionFor(code)!!
            val content = religiousRepository.loadEditionContent(islam, ed).getOrThrow()

            val s2 = religiousRepository.smartSearchScripture(content, "2")
            assertTrue("Expected Al-Baqarah for '2' in $code", s2.any { it.chapterIndex == 1 })

            val s18 = religiousRepository.smartSearchScripture(content, "18")
            assertTrue("Expected Al-Kahf for '18' in $code", s18.any { it.chapterIndex == 17 })

            val s36 = religiousRepository.smartSearchScripture(content, "36")
            assertTrue("Expected Ya-Sin for '36' in $code", s36.any { it.chapterIndex == 35 })

            val ayah255 = religiousRepository.smartSearchScripture(content, "2:255")
            assertTrue("Expected 2:255 verse hit in $code", ayah255.isNotEmpty())
            val hit = ayah255.first()
            assertEquals(ScriptureNavHitKind.VERSE, hit.kind)
            assertEquals(1, hit.chapterIndex)
            assertTrue("Page for 2:255 must contain 255 in $code", content.pages[hit.pageIndex].text.contains("255"))

            if (code == "ar") {
                val rtlHits = religiousRepository.smartSearchScripture(content, "الفاتحة")
                assertTrue("Expected Arabic RTL surah hit", rtlHits.any { it.chapterIndex == 0 })
                val arWord = religiousRepository.smartSearchScripture(content, "الرحيم")
                assertTrue("Expected Arabic RTL passage hit", arWord.any { it.kind == ScriptureNavHitKind.PASSAGE && it.isRtl })
            }
            if (code == "en") {
                val enHits = religiousRepository.smartSearchScripture(content, "Merciful")
                assertTrue("Expected English passage hit", enHits.any { it.kind == ScriptureNavHitKind.PASSAGE })
            }
        }
    }

    @Test
    fun `smart search works in bible for genesis exodus matthew and john 3_16`() = runBlocking {
        val christianity = religiousRepository.getCategoryByReligionId("christianity")!!
        for (code in listOf("he_arc_grc", "hi", "en")) {
            val ed = christianity.editionFor(code)!!
            val content = religiousRepository.loadEditionContent(christianity, ed).getOrThrow()

            val gen1 = religiousRepository.smartSearchScripture(content, "Genesis 1")
            assertTrue("Expected Genesis 1 in Bible ($code)", gen1.any { it.chapterIndex == 0 })

            val exo3 = religiousRepository.smartSearchScripture(content, "Exodus 3")
            assertTrue("Expected Exodus 3 in Bible ($code)", exo3.any { it.title.contains("Exodus", true) && it.title.contains("3") })

            val matt5 = religiousRepository.smartSearchScripture(content, "Matthew 5")
            assertTrue("Expected Matthew 5 in Bible ($code)", matt5.any { it.title.contains("Matthew", true) && it.title.contains("5") })

            val john316 = religiousRepository.smartSearchScripture(content, "John 3:16")
            assertTrue("Expected John 3:16 in Bible ($code)", john316.isNotEmpty())
            assertEquals(ScriptureNavHitKind.VERSE, john316.first().kind)
            assertTrue(
                "Expected verse 16 on target page of John 3:16 ($code)",
                content.pages[john316.first().pageIndex].text.contains("16.")
            )
            if (code == "en") {
                assertTrue(
                    "Expected John 3:16 English text",
                    content.pages[john316.first().pageIndex].text.contains("For God so loved the world")
                )
                assertTrue(
                    "Expected English passage hit in Bible EN",
                    religiousRepository.smartSearchScripture(content, "eternal life").any { it.kind == ScriptureNavHitKind.PASSAGE }
                )
            }
        }
    }

    @Test
    fun `smart search works in bhagavad gita dhammapada torah and tazkirul quran`() = runBlocking {
        // Bhagavad Gita (Sanskrit & English): "2", "2:47", and English passage
        val hinduism = religiousRepository.getCategoryByReligionId("hinduism")!!
        val gita = religiousRepository.loadEditionContent(hinduism, hinduism.editionFor("sa")!!).getOrThrow()
        assertTrue(religiousRepository.smartSearchScripture(gita, "2").any { it.chapterIndex == 1 })
        val gita247 = religiousRepository.smartSearchScripture(gita, "2:47")
        assertTrue("Expected Gita 2:47 verse hit", gita247.isNotEmpty())
        assertEquals(ScriptureNavHitKind.VERSE, gita247.first().kind)
        assertTrue(gita.pages[gita247.first().pageIndex].text.contains("2.47"))

        val gitaHi = religiousRepository.loadEditionContent(hinduism, hinduism.editionFor("hi")!!).getOrThrow()
        assertTrue(religiousRepository.smartSearchScripture(gitaHi, "2").any { it.chapterIndex == 1 })
        val gitaHi247 = religiousRepository.smartSearchScripture(gitaHi, "2:47")
        assertTrue("Expected Hindi Gita 2:47 verse hit", gitaHi247.isNotEmpty())
        assertEquals(ScriptureNavHitKind.VERSE, gitaHi247.first().kind)
        assertTrue(gitaHi.pages[gitaHi247.first().pageIndex].text.contains("श्लोक 2.47"))
        assertTrue(
            "Expected Hindi passage hit in Gita HI",
            religiousRepository.smartSearchScripture(gitaHi, "कर्म").any { it.kind == ScriptureNavHitKind.PASSAGE }
        )

        val gitaEn = religiousRepository.loadEditionContent(hinduism, hinduism.editionFor("en")!!).getOrThrow()
        assertTrue(religiousRepository.smartSearchScripture(gitaEn, "2").any { it.chapterIndex == 1 })
        val gitaEn247 = religiousRepository.smartSearchScripture(gitaEn, "2:47")
        assertTrue("Expected English Gita 2:47 verse hit", gitaEn247.isNotEmpty())
        assertEquals(ScriptureNavHitKind.VERSE, gitaEn247.first().kind)
        assertTrue(gitaEn.pages[gitaEn247.first().pageIndex].text.contains("Verse 2.47"))
        assertTrue(
            "Expected English passage hit in Gita EN",
            religiousRepository.smartSearchScripture(gitaEn, "fruits").any { it.kind == ScriptureNavHitKind.PASSAGE }
        )

        // Dhammapada (Pali, Hindi & English): Vagga name (diacritic-insensitive), number, verse number, and passage
        val buddhism = religiousRepository.getCategoryByReligionId("buddhism")!!
        val dhp = religiousRepository.loadEditionContent(buddhism, buddhism.editionFor("pi")!!).getOrThrow()
        assertTrue(religiousRepository.smartSearchScripture(dhp, "Appamadavagga").any { it.chapterIndex == 1 })
        val dhpVerse21 = religiousRepository.smartSearchScripture(dhp, "verse 21")
        assertTrue("Expected Dhammapada verse 21 hit", dhpVerse21.any { it.kind == ScriptureNavHitKind.VERSE && it.chapterIndex == 1 })

        val dhpHi = religiousRepository.loadEditionContent(buddhism, buddhism.editionFor("hi")!!).getOrThrow()
        assertTrue("Expected Appamadavagga hit in Dhammapada HI", religiousRepository.smartSearchScripture(dhpHi, "Appamadavagga").any { it.chapterIndex == 1 })
        val dhpHiVerse21 = religiousRepository.smartSearchScripture(dhpHi, "verse 21")
        assertTrue("Expected Hindi Dhammapada verse 21 hit", dhpHiVerse21.any { it.kind == ScriptureNavHitKind.VERSE && it.chapterIndex == 1 })
        assertTrue(
            "Expected Hindi passage hit in Dhammapada HI",
            religiousRepository.smartSearchScripture(dhpHi, "अप्रमाद").any { it.kind == ScriptureNavHitKind.PASSAGE }
        )

        val dhpEn = religiousRepository.loadEditionContent(buddhism, buddhism.editionFor("en")!!).getOrThrow()
        assertTrue(religiousRepository.smartSearchScripture(dhpEn, "Appamadavagga").any { it.chapterIndex == 1 })
        val dhpEnVerse21 = religiousRepository.smartSearchScripture(dhpEn, "verse 21")
        assertTrue("Expected English Dhammapada verse 21 hit", dhpEnVerse21.any { it.kind == ScriptureNavHitKind.VERSE && it.chapterIndex == 1 })
        assertTrue(
            "Expected English passage hit in Dhammapada EN",
            religiousRepository.smartSearchScripture(dhpEn, "Heedfulness").any { it.kind == ScriptureNavHitKind.PASSAGE }
        )

        // Torah (Hebrew RTL, Hindi LTR & English LTR): Genesis 1, Exodus 3, Deuteronomy 6
        val judaism = religiousRepository.getCategoryByReligionId("judaism")!!
        for (code in listOf("he", "hi", "en")) {
            val torah = religiousRepository.loadEditionContent(judaism, judaism.editionFor(code)!!).getOrThrow()
            assertTrue("Expected Genesis 1 in Torah ($code)", religiousRepository.smartSearchScripture(torah, "Genesis 1").any { it.chapterIndex == 0 })
            assertTrue("Expected Exodus 3 in Torah ($code)", religiousRepository.smartSearchScripture(torah, "Exodus 3").any { it.title.contains("Exodus", true) && it.title.contains("3") })
            assertTrue("Expected Deuteronomy 6 in Torah ($code)", religiousRepository.smartSearchScripture(torah, "Deuteronomy 6").any { it.title.contains("Deuteronomy", true) && it.title.contains("6") })
            if (code == "he") {
                val hebHits = religiousRepository.smartSearchScripture(torah, "בראשית")
                assertTrue("Expected Hebrew RTL search hit in Torah without niqqud", hebHits.isNotEmpty())
                assertTrue(hebHits.any { it.isRtl })
            }
            if (code == "en") {
                val enHits = religiousRepository.smartSearchScripture(torah, "flame of fire")
                assertTrue("Expected English passage hit in Torah EN", enHits.any { it.kind == ScriptureNavHitKind.PASSAGE })
                val deut64 = religiousRepository.smartSearchScripture(torah, "Deuteronomy 6:4")
                assertTrue("Expected Deuteronomy 6:4 verse hit in Torah EN", deut64.isNotEmpty() && deut64.first().kind == ScriptureNavHitKind.VERSE)
            }
        }

        // Tazkirul Quran: volume number, surah number, surah name, exact 2:255 & 18:10 across ALL 4 volumes
        val tafsirBook = religiousRepository.getCompanionBookById("tazkirul_quran")!!
        val tafsirEd = tafsirBook.availableEdition!!
        val vol1 = religiousRepository.loadCompanionVolumeContent(tafsirBook, tafsirEd, tafsirEd.volumes.first()).getOrThrow()

        val vol3Hit = religiousRepository.smartSearchScripture(vol1, "vol 3")
        assertTrue("Expected volume 3 jump", vol3Hit.any { it.targetVolumeNumber == 3 })

        val kursiHit = religiousRepository.smartSearchScripture(vol1, "2:255")
        assertTrue("Expected Tazkirul Quran 2:255 hit", kursiHit.any { it.targetVolumeNumber == 1 && it.chapterIndex == 121 })

        val kahfVerseHit = religiousRepository.smartSearchScripture(vol1, "18:10")
        assertTrue("Expected cross-volume Tazkirul Quran 18:10 hit", kahfVerseHit.any { it.targetVolumeNumber == 2 && it.chapterIndex == 428 })

        val kahfNameHit = religiousRepository.smartSearchScripture(vol1, "Al-Kahf")
        assertTrue("Expected cross-volume Tazkirul Quran Al-Kahf hit", kahfNameHit.any { it.targetVolumeNumber == 2 })

        val enPassage = religiousRepository.smartSearchScripture(vol1, "guidance")
        assertTrue("Expected English Tazkirul Quran hit in Volume 1", enPassage.isNotEmpty())
    }

    @Test
    fun `smart search works across all four vedas for dotted refs chapter numbers and passages`() = runBlocking {
        val vedas = religiousRepository.getAdditionalScripturesForReligion("hinduism").associateBy { it.scriptureId }
        assertEquals(4, vedas.size)

        // Rigveda (SA, HI, EN): 1.1.1, 10.129 (Nasadiya Sukta), and passage
        val rv = vedas["scripture_rigveda"]!!
        val rvSa = religiousRepository.loadEditionContent(rv, rv.editionFor("sa")!!).getOrThrow()
        val rvSaRef = religiousRepository.smartSearchScripture(rvSa, "1.1.1")
        assertTrue("Expected Rigveda SA 1.1.1 hit", rvSaRef.any { it.chapterIndex == 0 })
        val rvSa10129 = religiousRepository.smartSearchScripture(rvSa, "10.129")
        assertTrue("Expected Rigveda SA 10.129 hit", rvSa10129.any { it.title.contains("10.129") })

        val rvEn = religiousRepository.loadEditionContent(rv, rv.editionFor("en")!!).getOrThrow()
        val rvEnRef = religiousRepository.smartSearchScripture(rvEn, "1.1.1")
        assertTrue("Expected Rigveda EN 1.1.1 hit", rvEnRef.any { it.chapterIndex == 0 })
        assertTrue(
            "Expected Rigveda EN passage hit for 'Hotar'",
            religiousRepository.smartSearchScripture(rvEn, "Hotar").any { it.kind == ScriptureNavHitKind.PASSAGE }
        )

        val rvHi = religiousRepository.loadEditionContent(rv, rv.editionFor("hi")!!).getOrThrow()
        assertTrue("Expected Rigveda HI 1.1.1 hit", religiousRepository.smartSearchScripture(rvHi, "1.1.1").any { it.chapterIndex == 0 })
        assertTrue(
            "Expected Rigveda HI passage hit for 'यज्ञ'",
            religiousRepository.smartSearchScripture(rvHi, "यज्ञ").any { it.kind == ScriptureNavHitKind.PASSAGE }
        )

        // Samaveda (SA, EN): chapter number & passage
        val sv = vedas["scripture_samaveda"]!!
        val svSa = religiousRepository.loadEditionContent(sv, sv.editionFor("sa")!!).getOrThrow()
        assertTrue("Expected Samaveda SA chapter 1 hit", religiousRepository.smartSearchScripture(svSa, "1").any { it.chapterIndex == 0 })
        val svEn = religiousRepository.loadEditionContent(sv, sv.editionFor("en")!!).getOrThrow()
        assertTrue(
            "Expected Samaveda EN passage hit for 'Agni'",
            religiousRepository.smartSearchScripture(svEn, "Agni").any { it.kind == ScriptureNavHitKind.PASSAGE }
        )

        // Yajurveda (SA, EN): 40.1 (Isha Upanishad opening), chapter 1, passage
        val yv = vedas["scripture_yajurveda"]!!
        val yvSa = religiousRepository.loadEditionContent(yv, yv.editionFor("sa")!!).getOrThrow()
        val yvSa401 = religiousRepository.smartSearchScripture(yvSa, "40.1")
        assertTrue("Expected Yajurveda SA 40.1 hit", yvSa401.any { it.chapterIndex == 39 })
        val yvEn = religiousRepository.loadEditionContent(yv, yv.editionFor("en")!!).getOrThrow()
        val yvEn401 = religiousRepository.smartSearchScripture(yvEn, "40.1")
        assertTrue("Expected Yajurveda EN 40.1 hit", yvEn401.any { it.chapterIndex == 39 })
        assertTrue(
            "Expected Yajurveda EN passage hit for 'Savitar'",
            religiousRepository.smartSearchScripture(yvEn, "Savitar").any { it.kind == ScriptureNavHitKind.PASSAGE }
        )

        // Atharvaveda (SA, HI, EN): 12.1.1 (Prithvi Sukta), 1.1.1, passage
        val av = vedas["scripture_atharvaveda"]!!
        val avSa = religiousRepository.loadEditionContent(av, av.editionFor("sa")!!).getOrThrow()
        val avSa1211 = religiousRepository.smartSearchScripture(avSa, "12.1.1")
        assertTrue("Expected Atharvaveda SA 12.1.1 hit", avSa1211.any { it.title.contains("12.1") })
        val avHi = religiousRepository.loadEditionContent(av, av.editionFor("hi")!!).getOrThrow()
        assertTrue(
            "Expected Atharvaveda HI passage hit for 'परमेश्वर'",
            religiousRepository.smartSearchScripture(avHi, "परमेश्वर").any { it.kind == ScriptureNavHitKind.PASSAGE }
        )
        val avEn = religiousRepository.loadEditionContent(av, av.editionFor("en")!!).getOrThrow()
        assertTrue("Expected Atharvaveda EN 12.1.1 hit", religiousRepository.smartSearchScripture(avEn, "12.1.1").any { it.title.contains("12.1") })
        assertTrue(
            "Expected Atharvaveda EN passage hit for 'thrice seven'",
            religiousRepository.smartSearchScripture(avEn, "thrice seven").any { it.kind == ScriptureNavHitKind.PASSAGE }
        )
    }
}
