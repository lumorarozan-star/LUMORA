package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LumoraDatabase
import com.example.data.religious.ReligiousRepository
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
class ReligiousLibraryTest {

    private lateinit var context: Context
    private lateinit var db: LumoraDatabase
    private lateinit var repository: ReligiousRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, LumoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ReligiousRepository(context, db.religiousDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `manifest contains all 5 religion categories with honest edition status and license attribution`() {
        val categories = repository.getCategories()
        assertEquals(5, categories.size)
        val ids = categories.map { it.religionId }.toSet()
        assertEquals(setOf("islam", "christianity", "hinduism", "buddhism", "judaism"), ids)

        categories.forEach { cat ->
            assertTrue("Missing original edition for ${cat.name}", cat.originalEdition != null)
            cat.editions.forEach { ed ->
                if (ed.available) {
                    assertTrue("Missing license for ${cat.name} ${ed.languageCode}", ed.licenseName.isNotBlank())
                    assertTrue("Missing attribution for ${cat.name} ${ed.languageCode}", ed.attribution.isNotBlank())
                    assertTrue("Missing source URL for ${cat.name} ${ed.languageCode}", ed.sourceUrl.isNotBlank())
                    assertTrue("Missing assetPath for ${cat.name} ${ed.languageCode}", ed.assetPath.isNotBlank())
                    assertTrue("Zero verses for ${cat.name} ${ed.languageCode}", ed.verseCount > 0)
                } else {
                    assertTrue(
                        "Unavailable edition ${cat.name} ${ed.languageCode} must state honest reason",
                        ed.unavailableReason.isNotBlank()
                    )
                    assertTrue(ed.assetPath.isBlank())
                }
            }
        }
    }

    @Test
    fun `all 16 bundled scripture lbook files load offline with exact completeness and RTL flags`() = runBlocking {
        val categories = repository.getCategories()
        val expectedCounts = mapOf(
            "scripture_quran::ar" to Pair(114, 6236),
            "scripture_quran::hi" to Pair(114, 6236),
            "scripture_quran::ur" to Pair(114, 6236),
            "scripture_quran::en" to Pair(114, 6236),
            "scripture_bible::he_arc_grc" to Pair(1189, 31152),
            "scripture_bible::hi" to Pair(1189, 31104),
            "scripture_bible::en" to Pair(1189, 31098),
            "scripture_gita::sa" to Pair(18, 701),
            "scripture_gita::hi" to Pair(18, 701),
            "scripture_gita::en" to Pair(18, 701),
            "scripture_dhammapada::pi" to Pair(26, 423),
            "scripture_dhammapada::hi" to Pair(26, 423),
            "scripture_dhammapada::en" to Pair(26, 423),
            "scripture_torah::he" to Pair(187, 5853),
            "scripture_torah::hi" to Pair(187, 5852),
            "scripture_torah::en" to Pair(187, 5852),
        )
        var loadedCount = 0
        for (cat in categories) {
            for (ed in cat.availableEditions) {
                val res = repository.loadEditionContent(cat, ed)
                assertTrue("Failed loading ${cat.scriptureId}::${ed.languageCode}: ${res.exceptionOrNull()}", res.isSuccess)
                val content = res.getOrThrow()
                val key = "${cat.scriptureId}::${ed.languageCode}"
                val expected = expectedCounts[key]
                assertNotNull("Unexpected edition key $key", expected)
                assertEquals("Chapter count mismatch for $key", expected!!.first, content.chapters.size)
                assertEquals("Verse count mismatch for $key", expected.second, content.verseCount)
                assertTrue("Empty pages for $key", content.pages.isNotEmpty())
                loadedCount++

                when (key) {
                    "scripture_quran::ar" -> {
                        assertTrue("Quran Arabic must be RTL", content.chapters.first().isRtl)
                        assertTrue(content.chapters.first().body.contains('\u0627')) // Arabic letter Alef
                    }
                    "scripture_quran::ur" -> {
                        assertTrue("Quran Urdu must be RTL", content.chapters.first().isRtl)
                        assertTrue(
                            "Expected Arabic/Urdu script in Quran Urdu",
                            content.chapters.first().body.any { it in '\u0600'..'\u06FF' }
                        )
                    }
                    "scripture_quran::en" -> {
                        assertFalse("Quran English must be LTR", content.chapters.first().isRtl)
                        assertTrue(
                            "Expected authentic Saheeh International English text in Al-Fatihah",
                            content.chapters.first().body.contains("Allāh", ignoreCase = true)
                        )
                    }
                    "scripture_torah::he" -> {
                        assertTrue("Torah Hebrew must be RTL", content.chapters.first().isRtl)
                    }
                    "scripture_bible::he_arc_grc" -> {
                        assertTrue("Bible OT (Genesis) must be RTL", content.chapters.first().isRtl)
                        assertFalse("Bible NT (Revelation) must be LTR", content.chapters.last().isRtl)
                    }
                    "scripture_bible::en" -> {
                        assertFalse("English Bible must be LTR", content.chapters.first().isRtl)
                        assertTrue(content.chapters.first().body.contains("In the beginning, God created the heavens and the earth."))
                        assertTrue(content.chapters.last().body.contains("The grace of the Lord Jesus Christ be with all the saints. Amen."))
                    }
                    "scripture_torah::en" -> {
                        assertFalse("English Torah must be LTR", content.chapters.first().isRtl)
                        assertTrue(content.chapters.first().body.contains("In the beginning, God created the heavens and the earth."))
                        assertEquals("Deuteronomy 34", content.chapters.last().title)
                        assertTrue(content.chapters.last().body.contains("which Moses did in the sight of all Israel."))
                    }
                    "scripture_quran::hi", "scripture_bible::hi", "scripture_torah::hi", "scripture_gita::sa" -> {
                        assertFalse("Devanagari edition $key must be LTR", content.chapters.first().isRtl)
                        assertTrue(
                            "Expected Devanagari characters in $key",
                            content.chapters.first().body.any { it in '\u0900'..'\u097F' }
                        )
                    }
                    "scripture_gita::hi" -> {
                        assertFalse("Hindi Bhagavad Gita must be LTR", content.chapters.first().isRtl)
                        assertTrue("Expected Devanagari characters in Gita HI", content.chapters.first().body.any { it in '\u0900'..'\u097F' })
                        assertTrue("Expected श्लोक 1.1 in Hindi Gita", content.chapters.first().body.contains("श्लोक 1.1"))
                        assertTrue("Expected श्लोक 2.47 in Hindi Gita", content.chapters[1].body.contains("श्लोक 2.47"))
                        assertTrue("Expected श्लोक 13.1 in Hindi Gita", content.chapters[12].body.contains("श्लोक 13.1"))
                        assertTrue("Expected श्लोक 18.78 in Hindi Gita", content.chapters[17].body.contains("श्लोक 18.78"))
                    }
                    "scripture_gita::en" -> {
                        assertFalse("English Bhagavad Gita must be LTR", content.chapters.first().isRtl)
                        assertTrue("Expected Verse 1.1 in English Gita", content.chapters.first().body.contains("Verse 1.1"))
                        assertTrue("Expected Verse 2.47 in English Gita", content.chapters[1].body.contains("Verse 2.47"))
                        assertTrue("Expected authentic Besant 2.47 wording", content.chapters[1].body.contains("action only, never with its fruits"))
                        assertFalse("No CSS leak in English Gita", content.chapters.any { it.body.contains("mw-parser-output") })
                        assertFalse("No Devanagari leak in English Gita", content.chapters.any { ch -> ch.body.any { it in '\u0900'..'\u097F' } })
                    }
                    "scripture_dhammapada::pi" -> {
                        assertFalse("Pali Dhammapada must be LTR", content.chapters.first().isRtl)
                        assertTrue(content.chapters.first().body.contains("Manopubbaṅgamā"))
                    }
                    "scripture_dhammapada::hi" -> {
                        assertFalse("Hindi Dhammapada must be LTR", content.chapters.first().isRtl)
                        assertTrue("Expected Devanagari characters in Dhammapada HI", content.chapters.first().body.any { it in '\u0900'..'\u097F' })
                        assertTrue("Expected verse 1 marker in Dhammapada HI", content.chapters.first().body.startsWith("1.\n"))
                        assertTrue("Expected verse 21 marker in Vagga 2", content.chapters[1].body.contains("21.\n"))
                        assertTrue("Expected verse 423 marker in Vagga 26", content.chapters[25].body.contains("423.\n"))
                        assertFalse("No Vatthu headings leaked into Hindi Dhammapada body", content.chapters.any { it.body.contains("vatthu", ignoreCase = true) })
                    }
                    "scripture_dhammapada::en" -> {
                        assertFalse("English Dhammapada must be LTR", content.chapters.first().isRtl)
                        assertTrue("Expected authentic Sujato opening verse", content.chapters.first().body.contains("Intention is the leader"))
                        assertTrue("Expected verse 21 in Vagga 2", content.chapters[1].body.contains("Heedfulness is the state free of death"))
                    }
                }
            }
        }
        assertEquals(16, loadedCount)
    }

    @Test
    fun `progress and bookmarks remain strictly independent per scripture and language edition`() = runBlocking {
        repository.saveProgress("scripture_quran", "ar", pageIndex = 12, totalPages = 400, chapterIndex = 3)
        repository.saveProgress("scripture_quran", "hi", pageIndex = 47, totalPages = 900, chapterIndex = 10)

        repository.toggleBookmark(
            scriptureId = "scripture_quran",
            languageCode = "ar",
            pageIndex = 12,
            chapterIndex = 3,
            chapterTitle = "Surah 4",
            snippet = "AR snippet",
            currentlyBookmarked = false,
        )
        repository.toggleBookmark(
            scriptureId = "scripture_quran",
            languageCode = "hi",
            pageIndex = 47,
            chapterIndex = 10,
            chapterTitle = "सूरह 11",
            snippet = "HI snippet",
            currentlyBookmarked = false,
        )

        val progress = repository.allProgress.first()
        assertEquals(2, progress.size)
        val arProg = progress.first { it.languageCode == "ar" }
        val hiProg = progress.first { it.languageCode == "hi" }
        assertEquals(12, arProg.lastPage)
        assertEquals(47, hiProg.lastPage)

        val arBms = repository.allBookmarks.first().filter { it.languageCode == "ar" }
        val hiBms = repository.allBookmarks.first().filter { it.languageCode == "hi" }
        assertEquals(1, arBms.size)
        assertEquals(1, hiBms.size)
        assertEquals(12, arBms.first().pageIndex)
        assertEquals(47, hiBms.first().pageIndex)
    }

    @Test
    fun `in-scripture search returns accurate matching pages`() = runBlocking {
        val gita = repository.getCategoryByReligionId("hinduism")!!
        val sa = gita.editionFor("sa")!!
        val content = repository.loadEditionContent(gita, sa).getOrThrow()

        val hits = repository.searchInScripture(content, "धर्मक्षेत्रे")
        assertTrue("Expected search hit for धर्मक्षेत्रे in Bhagavad Gita", hits.isNotEmpty())
        assertEquals(0, hits.first().chapterIndex)
        assertEquals(0, hits.first().pageIndex)

        val dhp = repository.getCategoryByReligionId("buddhism")!!
        val pi = dhp.editionFor("pi")!!
        val dhpContent = repository.loadEditionContent(dhp, pi).getOrThrow()
        val dhpHits = repository.searchInScripture(dhpContent, "manopubba")
        assertTrue("Expected case-insensitive search hit in Dhammapada", dhpHits.isNotEmpty())

        val gitaHi = repository.loadEditionContent(gita, gita.editionFor("hi")!!).getOrThrow()
        val gitaHiHits = repository.searchInScripture(gitaHi, "कर्म")
        assertTrue("Expected Hindi search hit for कर्म in Bhagavad Gita HI", gitaHiHits.isNotEmpty())

        val dhpHi = repository.loadEditionContent(dhp, dhp.editionFor("hi")!!).getOrThrow()
        val dhpHiHits = repository.searchInScripture(dhpHi, "अप्रमाद")
        assertTrue("Expected Hindi search hit for अप्रमाद in Dhammapada HI", dhpHiHits.isNotEmpty())
    }

    @Test
    fun `hindi gita and hindi dhammapada keep independent progress and bookmarks`() = runBlocking {
        repository.saveProgress("scripture_gita", "sa", pageIndex = 1, totalPages = 50, chapterIndex = 0)
        repository.saveProgress("scripture_gita", "hi", pageIndex = 9, totalPages = 60, chapterIndex = 1)
        repository.saveProgress("scripture_dhammapada", "hi", pageIndex = 4, totalPages = 40, chapterIndex = 1)
        repository.saveProgress("scripture_dhammapada", "pi", pageIndex = 0, totalPages = 30, chapterIndex = 0)

        repository.toggleBookmark("scripture_gita", "hi", 9, 1, "अध्याय 2", "कर्मफल", false)
        repository.toggleBookmark("scripture_dhammapada", "hi", 4, 1, "2. Appamādavagga", "अप्रमाद", false)

        val allProg = repository.allProgress.first()
        assertEquals(9, allProg.first { it.scriptureId == "scripture_gita" && it.languageCode == "hi" }.lastPage)
        assertEquals(1, allProg.first { it.scriptureId == "scripture_gita" && it.languageCode == "sa" }.lastPage)
        assertEquals(4, allProg.first { it.scriptureId == "scripture_dhammapada" && it.languageCode == "hi" }.lastPage)
        assertEquals(0, allProg.first { it.scriptureId == "scripture_dhammapada" && it.languageCode == "pi" }.lastPage)

        val allBms = repository.allBookmarks.first()
        assertEquals(1, allBms.count { it.scriptureId == "scripture_gita" && it.languageCode == "hi" })
        assertEquals(0, allBms.count { it.scriptureId == "scripture_gita" && it.languageCode == "sa" })
        assertEquals(1, allBms.count { it.scriptureId == "scripture_dhammapada" && it.languageCode == "hi" })
    }

    @Test
    fun `quran surah search supports number english arabic hindi urdu aliases and ayah syntax`() {
        val surahs = repository.loadSurahMetadata()
        assertEquals(114, surahs.size)

        assertEquals(1, repository.searchSurahs("1").first().surah.number)
        assertEquals(2, repository.searchSurahs("2").first().surah.number)
        assertEquals(18, repository.searchSurahs("18").first().surah.number)
        assertEquals(36, repository.searchSurahs("36").first().surah.number)
        assertEquals(112, repository.searchSurahs("112").first().surah.number)

        assertTrue(repository.searchSurahs("Al-Kahf").any { it.surah.number == 18 })
        assertTrue(repository.searchSurahs("الفاتحة").any { it.surah.number == 1 })
        assertTrue(repository.searchSurahs("यासीन").any { it.surah.number == 36 })
        assertTrue(repository.searchSurahs("بقرہ").any { it.surah.number == 2 })

        val ayah255 = repository.searchSurahs("2:255")
        assertEquals(1, ayah255.size)
        assertEquals(2, ayah255.first().surah.number)
        assertEquals(255, ayah255.first().targetAyah)

        val ayah18_10 = repository.searchSurahs("18:10")
        assertEquals(1, ayah18_10.size)
        assertEquals(18, ayah18_10.first().surah.number)
        assertEquals(10, ayah18_10.first().targetAyah)
    }

    @Test
    fun `ayah navigation locates surah 2 ayah 255 inside quran editions`() = runBlocking {
        val islam = repository.getCategoryByReligionId("islam")!!
        for (code in listOf("ar", "hi", "ur", "en")) {
            val ed = islam.editionFor(code)!!
            val content = repository.loadEditionContent(islam, ed).getOrThrow()
            val pageIdx = repository.findPageForAyah(content, 2, 255)
            assertTrue("Expected valid page index for 2:255 in $code", pageIdx in content.pages.indices)
            val pageText = content.pages[pageIdx].text
            assertEquals("Page should belong to Surah 2 (chapterIndex 1) in $code", 1, content.pages[pageIdx].chapterIndex)
            assertTrue(
                "Expected verse marker 255 on page $pageIdx of $code",
                pageText.contains("255") || pageText.contains("٢٥٥")
            )
        }
    }

    @Test
    fun `tazkirul quran english 4-volume edition loads offline and hindi remains unbundled pending permission`() = runBlocking {
        val books = repository.getCompanionBooks()
        assertTrue("Expected Tazkirul Quran in companionBooks", books.isNotEmpty())
        assertTrue(
            "Tafsir Ibn Kathir must be completely removed from companionBooks",
            books.none { it.bookId == "tafsir_ibn_kathir" }
        )
        val tafsir = books.first { it.bookId == "tazkirul_quran" }
        assertEquals("Tazkirul Quran", tafsir.title)
        assertEquals("Maulana Wahiduddin Khan", tafsir.author)
        assertEquals(listOf("en"), tafsir.availableEditions.map { it.languageCode })

        // 1. Verify English 4 volumes (1,966 sections covering all 114 Surahs & 6,236 Ayahs)
        val enEd = tafsir.editionFor("en")!!
        assertFalse(enEd.isRtl)
        assertEquals(4, enEd.volumes.size)
        var enTotalSections = 0
        for (vol in enEd.volumes) {
            val res = repository.loadCompanionVolumeContent(tafsir, enEd, vol)
            assertTrue("Failed loading Tazkirul Quran EN vol ${vol.volumeNumber}: ${res.exceptionOrNull()}", res.isSuccess)
            val loaded = res.getOrThrow()
            assertFalse("Tazkirul Quran EN vol ${vol.volumeNumber} must be LTR", loaded.chapters.first().isRtl)
            assertTrue("Tazkirul Quran EN vol ${vol.volumeNumber} pages must not be empty", loaded.pages.isNotEmpty())
            assertTrue("No empty commentary sections allowed in vol ${vol.volumeNumber}", loaded.chapters.all { it.body.isNotBlank() })
            assertEquals(vol.sectionCount, loaded.chapters.size)
            enTotalSections += loaded.chapters.size
        }
        assertEquals(1966, enTotalSections)

        // Exact mapping for Ayat al-Kursi (2:255) in English -> Vol 1, ch[121]
        val kursiEn = repository.lookupTafsirForAyah(2, 255, "en")
        assertNotNull("Expected English Tazkirul Quran mapping for 2:255", kursiEn)
        assertEquals(1, kursiEn!!.volumeNumber)
        assertEquals(121, kursiEn.chapterIndex)

        val enVol1 = enEd.volumes.first { it.volumeNumber == 1 }
        val enVol1Content = repository.loadCompanionVolumeContent(tafsir, enEd, enVol1).getOrThrow()
        assertTrue(
            "Expected verbatim commentary for 2:255 at mapped chapter",
            enVol1Content.chapters[kursiEn.chapterIndex].body.contains("Unlike sincere devotees")
        )

        // Smart search inside Tazkirul Quran finds 2:255, volumes, and English passages
        val enRefHits = repository.smartSearchScripture(enVol1Content, "2:255")
        assertTrue("Expected Tazkirul Quran 2:255 lookup hit", enRefHits.any { it.targetVolumeNumber == 1 && it.chapterIndex == 121 })
        val enPassageHits = repository.smartSearchScripture(enVol1Content, "guidance")
        assertTrue("Expected Tazkirul Quran passage hit", enPassageHits.any { it.kind == com.example.data.religious.ScriptureNavHitKind.PASSAGE && !it.isRtl })

        // Verify reading progress & bookmarks keyed cleanly by (scriptureId, languageCode)
        repository.saveProgress("tazkirul_quran_v1", "en", 14, 120, 4)
        repository.toggleBookmark("tazkirul_quran_v1", "en", 14, 4, "Surah Al-Baqarah", "guidance", currentlyBookmarked = false)

        val allProg = repository.allProgress.first()
        assertEquals(14, allProg.first { it.scriptureId == "tazkirul_quran_v1" && it.languageCode == "en" }.lastPage)

        val allBms = repository.allBookmarks.first()
        assertEquals(1, allBms.count { it.scriptureId == "tazkirul_quran_v1" && it.languageCode == "en" })

        // Verify honest unavailability for Hindi edition awaiting written APK redistribution permission
        val unavailable = tafsir.editions.filter { !it.available }
        assertEquals(listOf("hi"), unavailable.map { it.languageCode })
        assertTrue(unavailable.first().volumes.isEmpty())
        assertTrue("Unavailable Hindi edition must explain verification status", unavailable.first().unavailableReason.isNotBlank())
    }

    @Test
    fun `al mukhtasar hindi v1 loads all 114 surahs and 6236 verbatim entries independently of tazkirul quran`() = runBlocking {
        val islamBooks = repository.getCompanionBooksForReligion("islam")
        assertEquals(listOf("tazkirul_quran", "al_mukhtasar"), islamBooks.map { it.bookId })

        val book = repository.getCompanionBookById("al_mukhtasar")!!
        assertEquals("Al-Mukhtasar — Hindi", book.title)
        assertEquals("Tafsir Center for Quranic Studies", book.author)
        assertEquals(listOf("hi"), book.availableEditions.map { it.languageCode })

        val hiEd = book.editionFor("hi")!!
        assertFalse(hiEd.isRtl)
        assertTrue(hiEd.displayLabel.contains("V1.0.0"))
        assertTrue(hiEd.attribution.contains("Tafsir Center for Quranic Studies"))
        assertTrue(hiEd.attribution.contains("QuranEnc.com"))
        assertTrue(hiEd.attribution.contains("V1.0.0"))
        assertEquals(4, hiEd.volumes.size)

        var totalEntries = 0
        for (vol in hiEd.volumes) {
            val res = repository.loadCompanionVolumeContent(book, hiEd, vol)
            assertTrue("Failed loading Al-Mukhtasar HI vol ${vol.volumeNumber}: ${res.exceptionOrNull()}", res.isSuccess)
            val loaded = res.getOrThrow()
            assertFalse(loaded.chapters.first().isRtl)
            assertTrue(loaded.pages.isNotEmpty())
            assertEquals(vol.sectionCount, loaded.chapters.size)
            assertTrue("No empty entries allowed", loaded.chapters.all { it.body.isNotBlank() })
            assertTrue("No replacement chars allowed", loaded.chapters.none { it.body.contains('\uFFFD') })
            totalEntries += loaded.chapters.size
        }
        assertEquals(6236, totalEntries)

        // Exact mapping for 2:255 -> Vol 1, ch[261] and 18:10 -> Vol 2, ch[989]
        val kursiHi = repository.lookupTafsirForAyah(2, 255, "hi", bookId = "al_mukhtasar")!!
        assertEquals(1, kursiHi.volumeNumber)
        assertEquals(261, kursiHi.chapterIndex)

        val kahfHi = repository.lookupTafsirForAyah(18, 10, "hi", bookId = "al_mukhtasar")!!
        assertEquals(2, kahfHi.volumeNumber)
        assertEquals(989, kahfHi.chapterIndex)

        // Verify exact verbatim preservation of source text (including unedited 114:1)
        val vol4 = repository.loadCompanionVolumeContent(book, hiEd, hiEd.volumes[3]).getOrThrow()
        assertTrue(
            "Source text must be preserved verbatim without silent editing",
            vol4.chapters.first { it.title.contains("Surah 114.") && it.title.endsWith("Ayah 1") }.body.contains("पानलहारी")
        )

        // Smart search inside Al-Mukhtasar Hindi finds vol 2, 2:255, 18:10, and Hindi keywords
        val vol1 = repository.loadCompanionVolumeContent(book, hiEd, hiEd.volumes[0]).getOrThrow()
        assertTrue(repository.smartSearchScripture(vol1, "vol 2").any { it.targetVolumeNumber == 2 })
        assertTrue(repository.smartSearchScripture(vol1, "2:255").any { it.targetVolumeNumber == 1 && it.chapterIndex == 261 })
        assertTrue(repository.smartSearchScripture(vol1, "18:10").any { it.targetVolumeNumber == 2 && it.chapterIndex == 989 })
        assertTrue(repository.smartSearchScripture(vol1, "अल्लाह").isNotEmpty())

        // Verify independent progress & bookmarks vs Tazkirul Quran English
        repository.saveProgress("tazkirul_quran_v1", "en", 14, 120, 4)
        repository.saveProgress("al_mukhtasar_v1", "hi", 42, 300, 12)
        repository.toggleBookmark("al_mukhtasar_v1", "hi", 42, 12, "Surah 2", "अल्लाह", currentlyBookmarked = false)

        val allProg = repository.allProgress.first()
        assertEquals(14, allProg.first { it.scriptureId == "tazkirul_quran_v1" && it.languageCode == "en" }.lastPage)
        assertEquals(42, allProg.first { it.scriptureId == "al_mukhtasar_v1" && it.languageCode == "hi" }.lastPage)

        val allBms = repository.allBookmarks.first()
        assertEquals(1, allBms.count { it.scriptureId == "al_mukhtasar_v1" && it.languageCode == "hi" })
        assertEquals(0, allBms.count { it.scriptureId == "tazkirul_quran_v1" && it.languageCode == "hi" })
    }

    @Test
    fun `all four vedas are listed under hinduism with honest edition status and license attribution`() {
        val vedas = repository.getAdditionalScripturesForReligion("hinduism")
        assertEquals(4, vedas.size)
        assertEquals(
            listOf("scripture_rigveda", "scripture_samaveda", "scripture_yajurveda", "scripture_atharvaveda"),
            vedas.map { it.scriptureId }
        )

        vedas.forEach { veda ->
            assertEquals("hinduism", veda.religionId)
            assertNotNull("Missing original Sanskrit edition for ${veda.name}", veda.originalEdition)
            veda.editions.forEach { ed ->
                if (ed.available) {
                    assertTrue("Missing license for ${veda.name} ${ed.languageCode}", ed.licenseName.isNotBlank())
                    assertTrue("Missing attribution for ${veda.name} ${ed.languageCode}", ed.attribution.isNotBlank())
                    assertTrue("Missing source URL for ${veda.name} ${ed.languageCode}", ed.sourceUrl.isNotBlank())
                    assertTrue("Missing assetPath for ${veda.name} ${ed.languageCode}", ed.assetPath.isNotBlank())
                    assertTrue("Zero verses for ${veda.name} ${ed.languageCode}", ed.verseCount > 0)
                } else {
                    assertTrue(
                        "Unavailable Veda edition ${veda.name} ${ed.languageCode} must state honest reason",
                        ed.unavailableReason.isNotBlank()
                    )
                    assertTrue(ed.assetPath.isBlank())
                }
            }
        }

        // Verify honest unavailability for Samaveda HI and Yajurveda HI (no proofread Unicode PD/open text)
        val samaveda = vedas.first { it.scriptureId == "scripture_samaveda" }
        val yajurveda = vedas.first { it.scriptureId == "scripture_yajurveda" }
        assertEquals(listOf("sa", "en"), samaveda.availableEditions.map { it.languageCode })
        assertEquals(listOf("sa", "en"), yajurveda.availableEditions.map { it.languageCode })
        val samavedaHi = samaveda.editions.first { it.languageCode == "hi" }
        val yajurvedaHi = yajurveda.editions.first { it.languageCode == "hi" }
        assertFalse(samavedaHi.available)
        assertFalse(yajurvedaHi.available)
        assertTrue(samavedaHi.unavailableReason.isNotBlank())
        assertTrue(yajurvedaHi.unavailableReason.isNotBlank())
    }

    @Test
    fun `all 10 bundled veda lbook files load offline with exact completeness and clean text`() = runBlocking {
        val vedas = repository.getAdditionalScripturesForReligion("hinduism")
        val expectedCounts = mapOf(
            "scripture_rigveda::sa" to Pair(1028, 10552),
            "scripture_rigveda::hi" to Pair(1028, 8766),
            "scripture_rigveda::en" to Pair(1028, 10552),
            "scripture_samaveda::sa" to Pair(17, 1875),
            "scripture_samaveda::en" to Pair(34, 1794),
            "scripture_yajurveda::sa" to Pair(40, 1975),
            "scripture_yajurveda::en" to Pair(40, 1966),
            "scripture_atharvaveda::sa" to Pair(731, 5933),
            "scripture_atharvaveda::hi" to Pair(731, 5933),
            "scripture_atharvaveda::en" to Pair(731, 5933),
        )

        var loadedCount = 0
        for (veda in vedas) {
            for (ed in veda.availableEditions) {
                val res = repository.loadEditionContent(veda, ed)
                assertTrue("Failed loading ${veda.scriptureId}::${ed.languageCode}: ${res.exceptionOrNull()}", res.isSuccess)
                val content = res.getOrThrow()
                val key = "${veda.scriptureId}::${ed.languageCode}"
                val expected = expectedCounts[key]
                assertNotNull("Unexpected Veda edition key $key", expected)
                assertEquals("Chapter count mismatch for $key", expected!!.first, content.chapters.size)
                assertEquals("Verse count mismatch for $key", expected.second, content.verseCount)
                assertTrue("Empty pages for $key", content.pages.isNotEmpty())
                assertFalse("Veda edition $key must be LTR", content.chapters.first().isRtl)
                loadedCount++

                when (key) {
                    "scripture_rigveda::sa" -> {
                        assertTrue(content.chapters.first().body.contains("मंत्र 1.1.1"))
                        assertTrue(content.chapters.first().body.any { it in '\u0900'..'\u097F' })
                    }
                    "scripture_rigveda::hi" -> {
                        assertTrue(content.chapters.first().body.contains("मंत्र 1.1.1"))
                        assertTrue(content.chapters.first().body.any { it in '\u0900'..'\u097F' })
                    }
                    "scripture_rigveda::en" -> {
                        assertTrue(content.chapters.first().body.contains("1.1.1"))
                        assertTrue(content.chapters.first().body.contains("Agni", ignoreCase = true))
                    }
                    "scripture_samaveda::sa" -> {
                        assertTrue(content.chapters.first().body.contains("मंत्र 1"))
                        assertFalse(
                            "PUA character U+F131 must be stripped from Samaveda SA",
                            content.chapters.any { it.body.contains('\uF131') }
                        )
                    }
                    "scripture_samaveda::en" -> {
                        assertTrue(content.chapters.first().body.contains("Agni", ignoreCase = true))
                    }
                    "scripture_yajurveda::sa" -> {
                        assertTrue(content.chapters.first().body.contains("मंत्र 1.1"))
                        assertTrue(content.chapters[39].body.contains("40.1"))
                    }
                    "scripture_yajurveda::en" -> {
                        assertTrue(content.chapters.first().body.contains("1.1"))
                        assertTrue(
                            "Yajurveda EN Book 23 should document Griffith's omitted verses 20-31",
                            content.chapters[22].body.contains("Book 23 verses 20–31") && content.chapters[22].body.contains("Griffith")
                        )
                    }
                    "scripture_atharvaveda::sa", "scripture_atharvaveda::hi" -> {
                        assertTrue(content.chapters.first().body.contains("मंत्र 1.1.1"))
                        assertTrue(content.chapters.first().body.any { it in '\u0900'..'\u097F' })
                    }
                    "scripture_atharvaveda::en" -> {
                        assertTrue(content.chapters.first().body.contains("1.1.1"))
                        assertTrue(content.chapters.first().body.contains("thrice seven", ignoreCase = true))
                    }
                }
            }
        }
        assertEquals(10, loadedCount)
    }

    @Test
    fun `vedas keep independent progress and bookmarks per scripture and language`() = runBlocking {
        repository.saveProgress("scripture_rigveda", "sa", pageIndex = 3, totalPages = 500, chapterIndex = 0)
        repository.saveProgress("scripture_rigveda", "en", pageIndex = 14, totalPages = 480, chapterIndex = 2)
        repository.saveProgress("scripture_atharvaveda", "hi", pageIndex = 22, totalPages = 600, chapterIndex = 5)
        repository.saveProgress("scripture_yajurveda", "sa", pageIndex = 7, totalPages = 120, chapterIndex = 1)

        repository.toggleBookmark("scripture_rigveda", "en", 14, 2, "Mandala 1 · Hymn 3", "Agni", false)
        repository.toggleBookmark("scripture_atharvaveda", "hi", 22, 5, "काण्ड 1 · सूक्त 6", "मंत्र", false)

        val allProg = repository.allProgress.first()
        assertEquals(3, allProg.first { it.scriptureId == "scripture_rigveda" && it.languageCode == "sa" }.lastPage)
        assertEquals(14, allProg.first { it.scriptureId == "scripture_rigveda" && it.languageCode == "en" }.lastPage)
        assertEquals(22, allProg.first { it.scriptureId == "scripture_atharvaveda" && it.languageCode == "hi" }.lastPage)
        assertEquals(7, allProg.first { it.scriptureId == "scripture_yajurveda" && it.languageCode == "sa" }.lastPage)

        val allBms = repository.allBookmarks.first()
        assertEquals(0, allBms.count { it.scriptureId == "scripture_rigveda" && it.languageCode == "sa" })
        assertEquals(1, allBms.count { it.scriptureId == "scripture_rigveda" && it.languageCode == "en" })
        assertEquals(1, allBms.count { it.scriptureId == "scripture_atharvaveda" && it.languageCode == "hi" })
    }

    @Test
    fun `english bible and english torah keep independent progress and bookmarks`() = runBlocking {
        repository.saveProgress("scripture_bible", "he_arc_grc", pageIndex = 5, totalPages = 800, chapterIndex = 0)
        repository.saveProgress("scripture_bible", "hi", pageIndex = 12, totalPages = 900, chapterIndex = 1)
        repository.saveProgress("scripture_bible", "en", pageIndex = 44, totalPages = 850, chapterIndex = 10)
        repository.saveProgress("scripture_torah", "he", pageIndex = 2, totalPages = 200, chapterIndex = 0)
        repository.saveProgress("scripture_torah", "en", pageIndex = 19, totalPages = 220, chapterIndex = 5)

        repository.toggleBookmark("scripture_bible", "en", 44, 10, "Genesis 11", "tower", false)
        repository.toggleBookmark("scripture_torah", "en", 19, 5, "Genesis 6", "Noah", false)

        val allProg = repository.allProgress.first()
        assertEquals(44, allProg.first { it.scriptureId == "scripture_bible" && it.languageCode == "en" }.lastPage)
        assertEquals(12, allProg.first { it.scriptureId == "scripture_bible" && it.languageCode == "hi" }.lastPage)
        assertEquals(5, allProg.first { it.scriptureId == "scripture_bible" && it.languageCode == "he_arc_grc" }.lastPage)
        assertEquals(19, allProg.first { it.scriptureId == "scripture_torah" && it.languageCode == "en" }.lastPage)
        assertEquals(2, allProg.first { it.scriptureId == "scripture_torah" && it.languageCode == "he" }.lastPage)

        val allBms = repository.allBookmarks.first()
        assertEquals(1, allBms.count { it.scriptureId == "scripture_bible" && it.languageCode == "en" })
        assertEquals(0, allBms.count { it.scriptureId == "scripture_bible" && it.languageCode == "hi" })
        assertEquals(1, allBms.count { it.scriptureId == "scripture_torah" && it.languageCode == "en" })
        assertEquals(0, allBms.count { it.scriptureId == "scripture_torah" && it.languageCode == "he" })
    }
}
