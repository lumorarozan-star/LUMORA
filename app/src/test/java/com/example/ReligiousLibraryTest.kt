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
    fun `tafsir ibn kathir arabic and urdu 8-volume editions load offline and stay independent`() = runBlocking {
        val books = repository.getCompanionBooks()
        assertTrue("Expected Tafsir Ibn Kathir in companionBooks", books.isNotEmpty())
        val tafsir = books.first { it.bookId == "tafsir_ibn_kathir" }
        assertEquals(
            "An essential companion for deeper understanding of the Quran. Explore detailed explanations, historical context and scholarly commentary on Quranic verses.",
            tafsir.description
        )
        assertEquals(listOf("ar", "ur"), tafsir.availableEditions.map { it.languageCode })

        // 1. Verify Arabic 8 volumes unchanged (1,911 sections)
        val arEd = tafsir.editionFor("ar")!!
        assertTrue(arEd.isRtl)
        assertEquals(8, arEd.volumes.size)
        var arTotalSections = 0
        for (vol in arEd.volumes) {
            val res = repository.loadCompanionVolumeContent(tafsir, arEd, vol)
            assertTrue("Failed loading Arabic Tafsir vol ${vol.volumeNumber}: ${res.exceptionOrNull()}", res.isSuccess)
            val loaded = res.getOrThrow()
            assertTrue("Arabic Tafsir vol ${vol.volumeNumber} must be RTL", loaded.chapters.first().isRtl)
            assertTrue("Arabic Tafsir vol ${vol.volumeNumber} pages must not be empty", loaded.pages.isNotEmpty())
            assertEquals(vol.sectionCount, loaded.chapters.size)
            arTotalSections += loaded.chapters.size
        }
        assertEquals(1911, arTotalSections)

        // Exact mapping for Ayat al-Kursi (2:255) in Arabic -> Vol 1, ch[165]
        val kursiAr = repository.lookupTafsirForAyah(2, 255, "ar")
        assertNotNull("Expected Arabic Tafsir mapping for 2:255", kursiAr)
        assertEquals(1, kursiAr!!.volumeNumber)
        assertEquals(165, kursiAr.chapterIndex)

        // 2. Verify Urdu 8 volumes (Tafsir-e-Muhammadi by Maulana Muhammad Junagarhi, d. 1941 — 1,967 sections)
        val urEd = tafsir.editionFor("ur")!!
        assertTrue(urEd.isRtl)
        assertEquals(8, urEd.volumes.size)
        var urTotalSections = 0
        for (vol in urEd.volumes) {
            val res = repository.loadCompanionVolumeContent(tafsir, urEd, vol)
            assertTrue("Failed loading Urdu Tafsir vol ${vol.volumeNumber}: ${res.exceptionOrNull()}", res.isSuccess)
            val loaded = res.getOrThrow()
            assertTrue("Urdu Tafsir vol ${vol.volumeNumber} must be RTL", loaded.chapters.first().isRtl)
            assertTrue("Urdu Tafsir vol ${vol.volumeNumber} pages must not be empty", loaded.pages.isNotEmpty())
            assertEquals(vol.sectionCount, loaded.chapters.size)
            assertTrue(
                "No residual modern Albani tags allowed in Urdu vol ${vol.volumeNumber}",
                loaded.chapters.none { it.body.contains("الألباني") || it.body.contains("ألباني") || it.body.contains("البانی") }
            )
            urTotalSections += loaded.chapters.size
        }
        assertEquals(1967, urTotalSections)

        // Exact mapping for Ayat al-Kursi (2:255) in Urdu -> Vol 1, ch[184]
        val kursiUr = repository.lookupTafsirForAyah(2, 255, "ur")
        assertNotNull("Expected Urdu Tafsir mapping for 2:255", kursiUr)
        assertEquals(1, kursiUr!!.volumeNumber)
        assertEquals(184, kursiUr.chapterIndex)

        val urVol1 = urEd.volumes.first { it.volumeNumber == 1 }
        val urVol1Content = repository.loadCompanionVolumeContent(tafsir, urEd, urVol1).getOrThrow()
        assertTrue(
            "Expected Ayat al-Kursi Urdu commentary at mapped chapter",
            urVol1Content.chapters[kursiUr.chapterIndex].body.contains("آیت الکرسی")
        )

        // Smart search inside Urdu Tafsir finds 2:255, volumes, and Urdu passages
        val urRefHits = repository.smartSearchScripture(urVol1Content, "2:255")
        assertTrue("Expected Urdu Tafsir 2:255 lookup hit", urRefHits.any { it.targetVolumeNumber == 1 && it.chapterIndex == 184 })
        val urPassageHits = repository.smartSearchScripture(urVol1Content, "آیت الکرسی")
        assertTrue("Expected Urdu Tafsir passage hit", urPassageHits.any { it.kind == com.example.data.religious.ScriptureNavHitKind.PASSAGE && it.isRtl })

        // Verify independent reading progress & bookmarks between Arabic and Urdu Vol 1
        repository.saveProgress("tafsir_ibn_kathir_v1", "ar", 12, 100, 3)
        repository.saveProgress("tafsir_ibn_kathir_v1", "ur", 37, 120, 8)
        repository.toggleBookmark("tafsir_ibn_kathir_v1", "ur", 37, 8, "آیت الکرسی", "آیت الکرسی", currentlyBookmarked = false)

        val allProg = repository.allProgress.first()
        assertEquals(12, allProg.first { it.scriptureId == "tafsir_ibn_kathir_v1" && it.languageCode == "ar" }.lastPage)
        assertEquals(37, allProg.first { it.scriptureId == "tafsir_ibn_kathir_v1" && it.languageCode == "ur" }.lastPage)

        val allBms = repository.allBookmarks.first()
        assertEquals(0, allBms.count { it.scriptureId == "tafsir_ibn_kathir_v1" && it.languageCode == "ar" })
        assertEquals(1, allBms.count { it.scriptureId == "tafsir_ibn_kathir_v1" && it.languageCode == "ur" })

        // Verify honest unavailability for copyrighted English/Hindi and missing Hinglish
        val unavailable = tafsir.editions.filter { !it.available }
        assertEquals(listOf("en", "hi", "hinglish"), unavailable.map { it.languageCode })
        unavailable.forEach {
            assertTrue("Unavailable Tafsir ${it.languageCode} must explain reason", it.unavailableReason.isNotBlank())
        }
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
