package com.example.ui.screens.religious

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.religious.CompanionBook
import com.example.data.religious.QuranSearchResult
import com.example.data.religious.ReligiousCategory
import com.example.data.religious.ScriptureBookmarkEntity
import com.example.data.religious.ScriptureEdition
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalLumoraColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.viewmodel.ReligiousLibraryState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReligiousCategoryScreen(
    category: ReligiousCategory,
    religiousState: ReligiousLibraryState,
    additionalBooks: List<ReligiousCategory> = emptyList(),
    onSearchSurahs: (String) -> List<QuranSearchResult> = { emptyList() },
    onBack: () -> Unit,
    onOpenEdition: (languageCode: String, initialPage: Int?, initialChapterIndex: Int?, initialAyah: Int?) -> Unit,
    onOpenScripture: (scriptureId: String) -> Unit = {},
    onOpenCompanionBook: (bookId: String) -> Unit = {},
    onToggleSaved: (currentlySaved: Boolean) -> Unit,
    onToggleFavorite: (currentlyFavorite: Boolean) -> Unit,
    onSetPreferredLanguage: (languageCode: String) -> Unit = {},
    onDeleteBookmark: (id: Long) -> Unit,
) {
    val extras = LocalLumoraColors.current
    val pref = religiousState.preferenceFor(category.scriptureId)
    val isSaved = pref?.isSavedInLibrary == true
    val isFavorite = pref?.isFavorite == true
    val isQuran = category.religionId == "islam"
    val isHinduismHub = category.religionId == "hinduism" &&
        category.scriptureId == "scripture_gita" &&
        additionalBooks.isNotEmpty()
    val companionBooks = religiousState.companionBooksFor(category.religionId)

    var selectedLangCode by remember(category.scriptureId, pref?.preferredLanguageCode) {
        mutableStateOf(
            category.editionFor(pref?.preferredLanguageCode)?.languageCode
                ?: category.originalEdition?.languageCode
                ?: ""
        )
    }
    var showInfoSheet by remember { mutableStateOf(false) }
    var surahQuery by remember { mutableStateOf("") }

    val surahMatches = remember(surahQuery, religiousState.surahs, isQuran) {
        if (!isQuran || surahQuery.isBlank()) emptyList()
        else onSearchSurahs(surahQuery).take(12)
    }

    val latestProgress = religiousState.latestProgressFor(category.scriptureId)
    val allBookmarks = religiousState.bookmarks
        .filter { it.scriptureId == category.scriptureId }
        .sortedByDescending { it.createdAt }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("religious_category_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showInfoSheet = true },
                        modifier = Modifier.testTag("religious_info_btn")
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = "Book information and licences")
                    }
                    IconButton(
                        onClick = { onToggleFavorite(isFavorite) },
                        modifier = Modifier.testTag("religious_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from favourites" else "Add to favourites",
                            tint = if (isFavorite) extras.goldAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { onToggleSaved(isSaved) },
                        modifier = Modifier.testTag("religious_save_button")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove from saved" else "Save scripture",
                            tint = if (isSaved) extras.goldAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Islam: Prominently show The Holy Quran and each separate commentary book
            if (isQuran && companionBooks.isNotEmpty()) {
                item {
                    val primaryEd = category.editionFor(selectedLangCode) ?: category.originalEdition
                    val edProg = primaryEd?.let { religiousState.progressFor(category.scriptureId, it.languageCode) }
                    val hasQuranProg = edProg != null && edProg.lastReadAt > 0L
                    val quranEditionsLabel = category.availableEditions.joinToString(", ") { it.shortLabel }
                    val totalIslamBooks = 1 + companionBooks.size

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Main Books",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = PlayfairDisplayFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "$totalIslamBooks BOOKS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = extras.goldAccent
                            )
                        }

                        // Main Book 1: The Holy Quran
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    if (primaryEd != null) {
                                        onOpenEdition(primaryEd.languageCode, edProg?.lastPage, edProg?.lastChapterIndex, null)
                                    }
                                }
                                .testTag("islam_main_book_quran")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ScriptureCoverArt(
                                        coverDrawable = category.coverDrawable,
                                        contentDescription = "${category.scriptureTitle} cover",
                                        accentHex = category.accentColorHex,
                                        goldHex = category.secondaryColorHex,
                                        elevation = 6.dp,
                                        cornerRadius = 8.dp,
                                        modifier = Modifier
                                            .width(82.dp)
                                            .aspectRatio(3f / 4f)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "BOOK 1 OF 2",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 0.8.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = extras.goldAccent
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = category.scriptureTitle,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = PlayfairDisplayFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = category.originalTitle,
                                            style = MaterialTheme.typography.titleSmall.copy(color = extras.goldAccent)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "114 Surahs · 6,236 Ayahs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${category.availableEditions.size} Editions: $quranEditionsLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (primaryEd != null) {
                                    Spacer(Modifier.height(14.dp))
                                    Button(
                                        onClick = {
                                            onOpenEdition(primaryEd.languageCode, edProg?.lastPage, edProg?.lastChapterIndex, null)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DeepNavy,
                                            contentColor = BrightGold
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("religious_primary_read_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (hasQuranProg) "Continue Quran · ${primaryEd.shortLabel}" else "Read Quran · ${primaryEd.shortLabel}",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        // Separate Quran Commentaries (independent works, NOT translations of one another)
                        companionBooks.forEachIndexed { idx, cBook ->
                            val availEds = cBook.editions.filter { it.available }
                            val edsLabel = availEds.joinToString(", ") { it.shortLabel }
                            val totalVols = availEds.firstOrNull()?.volumeCount ?: 0
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tafsir_recommended_badge_${cBook.bookId}"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = extras.goldAccent.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = extras.goldAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Highly Recommended — Essential Reading for Understanding the Quran",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                lineHeight = 16.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                TafsirMainBookCard(
                                    book = cBook,
                                    bookLabel = "BOOK ${idx + 2} OF $totalIslamBooks · SEPARATE COMMENTARY",
                                    editionsLabel = edsLabel,
                                    volumeCount = totalVols,
                                    cardTestTag = if (idx == 0) "islam_main_book_tafsir" else "islam_main_book_tafsir_${cBook.bookId}",
                                    buttonTestTag = if (idx == 0) "tafsir_primary_open_btn" else "tafsir_open_btn_${cBook.bookId}",
                                    onClick = { onOpenCompanionBook(cBook.bookId) }
                                )
                            }
                        }
                    }
                }
            } else if (isHinduismHub) {
                item {
                    val totalBooks = 1 + additionalBooks.size
                    val primaryEd = category.editionFor(selectedLangCode) ?: category.originalEdition
                    val edProg = primaryEd?.let { religiousState.progressFor(category.scriptureId, it.languageCode) }
                    val hasGitaProg = edProg != null && edProg.lastReadAt > 0L

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sacred Scriptures",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = PlayfairDisplayFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "$totalBooks BOOKS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = extras.goldAccent
                            )
                        }

                        // Book 1 of 5: Bhagavad Gita
                        HinduScriptureBookCard(
                            indexLabel = "BOOK 1 OF $totalBooks",
                            scripture = category,
                            statsLabel = "18 Chapters · 701 Verses",
                            buttonLabel = if (hasGitaProg && primaryEd != null) "Continue Gita · ${primaryEd.shortLabel}" else "Read Gita · ${primaryEd?.shortLabel ?: "Sanskrit"}",
                            testTag = "hinduism_book_gita",
                            onClick = {
                                if (primaryEd != null) {
                                    onOpenEdition(primaryEd.languageCode, edProg?.lastPage, edProg?.lastChapterIndex, null)
                                }
                            }
                        )

                        // Books 2–5: Rigveda, Samaveda, Yajurveda, Atharvaveda
                        additionalBooks.forEachIndexed { idx, veda ->
                            val vedaOrig = veda.originalEdition
                            val vedaStats = buildString {
                                if (vedaOrig != null) {
                                    append("${vedaOrig.chapterCount} ")
                                    append(
                                        when (veda.scriptureId) {
                                            "scripture_rigveda", "scripture_atharvaveda" -> "Suktas"
                                            "scripture_yajurveda" -> "Adhyayas"
                                            else -> "Sections"
                                        }
                                    )
                                    append(" · ${vedaOrig.verseCount} Mantras")
                                }
                            }
                            HinduScriptureBookCard(
                                indexLabel = "BOOK ${idx + 2} OF $totalBooks",
                                scripture = veda,
                                statsLabel = vedaStats.ifBlank { veda.subtitle },
                                buttonLabel = "Open ${veda.scriptureTitle}",
                                testTag = "hinduism_book_${veda.scriptureId}",
                                onClick = { onOpenScripture(veda.scriptureId) }
                            )
                        }
                    }
                }
            } else {
                // Refined Minimal Editorial Header for single-scripture categories
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ScriptureCoverArt(
                            coverDrawable = category.coverDrawable,
                            contentDescription = "${category.scriptureTitle} cover",
                            accentHex = category.accentColorHex,
                            goldHex = category.secondaryColorHex,
                            elevation = 10.dp,
                            cornerRadius = 10.dp,
                            modifier = Modifier
                                .width(138.dp)
                                .aspectRatio(3f / 4f)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = category.scriptureTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = category.originalTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = extras.goldAccent
                            )
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = category.originalLanguageLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        val primaryEd = category.editionFor(selectedLangCode) ?: category.originalEdition
                        if (primaryEd != null) {
                            val edProg = religiousState.progressFor(category.scriptureId, primaryEd.languageCode)
                            val hasProg = edProg != null && edProg.lastReadAt > 0L
                            Button(
                                onClick = {
                                    onOpenEdition(primaryEd.languageCode, edProg?.lastPage, edProg?.lastChapterIndex, null)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DeepNavy,
                                    contentColor = BrightGold
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth(0.78f)
                                    .height(48.dp)
                                    .testTag("religious_primary_read_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (hasProg) "Continue · ${primaryEd.shortLabel}" else "Read ${primaryEd.shortLabel}",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Clean Language Quick-Selector Pills (available editions)
            if (category.availableEditions.size > 1) {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(category.availableEditions, key = { "chip_${it.languageCode}" }) { ed ->
                            FilterChip(
                                selected = selectedLangCode == ed.languageCode,
                                onClick = {
                                    selectedLangCode = ed.languageCode
                                    onSetPreferredLanguage(ed.languageCode)
                                },
                                label = { Text(ed.shortLabel) },
                                modifier = Modifier.testTag("quran_lang_chip_${ed.languageCode}")
                            )
                        }
                    }
                }
            }

            // Instant Quran Surah & Ayah Search Bar
            if (isQuran) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Surah & Ayah Search",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        OutlinedTextField(
                            value = surahQuery,
                            onValueChange = { surahQuery = it },
                            placeholder = { Text("Surah number, name, or 2:255…") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Search, contentDescription = null, tint = extras.goldAccent)
                            },
                            trailingIcon = {
                                if (surahQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { surahQuery = "" },
                                        modifier = Modifier.testTag("quran_search_clear")
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quran_surah_search_input")
                        )
                        if (surahQuery.isNotBlank()) {
                            if (surahMatches.isEmpty()) {
                                Text(
                                    text = "No matching Surah found for \"$surahQuery\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        surahMatches.forEachIndexed { idx, match ->
                                            val s = match.surah
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        val ed = category.editionFor(selectedLangCode)
                                                            ?: category.originalEdition
                                                        if (ed != null) {
                                                            onOpenEdition(
                                                                ed.languageCode,
                                                                null,
                                                                s.number - 1,
                                                                match.targetAyah,
                                                            )
                                                        }
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                                    .testTag("quran_search_hit_${s.number}"),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${s.number}",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = extras.goldAccent
                                                    ),
                                                    modifier = Modifier.width(34.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    val label = if (match.targetAyah != null) {
                                                        "${s.nameEn} · Ayah ${match.targetAyah}"
                                                    } else {
                                                        s.nameEn
                                                    }
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "${s.nameHi} · ${s.ayahCount} verses",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    text = s.nameAr,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (idx < surahMatches.lastIndex) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quiet Continue Reading Card
            if (latestProgress != null) {
                val activeEdition = category.editionFor(latestProgress.languageCode)
                if (activeEdition != null) {
                    val total = latestProgress.totalPages.coerceAtLeast(1)
                    val ratio = ((latestProgress.lastPage + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onOpenEdition(activeEdition.languageCode, latestProgress.lastPage, latestProgress.lastChapterIndex, null)
                                }
                                .testTag("religious_continue_reading")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Continue Reading · ${activeEdition.shortLabel}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${(ratio * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extras.goldAccent
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = extras.goldAccent,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }

            // Clean Language Editions List
            item {
                Text(
                    text = when {
                        isQuran -> "The Holy Quran Editions"
                        isHinduismHub -> "Bhagavad Gita Editions"
                        else -> "Editions"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(category.availableEditions, key = { it.languageCode }) { edition ->
                val prog = religiousState.progressFor(category.scriptureId, edition.languageCode)
                val bmCount = religiousState.bookmarksFor(category.scriptureId, edition.languageCode).size
                CleanEditionRowCard(
                    edition = edition,
                    lastPage = prog?.lastPage ?: 0,
                    totalPages = prog?.totalPages ?: 0,
                    bookmarkCount = bmCount,
                    hasProgress = prog != null && prog.lastReadAt > 0L,
                    onOpen = {
                        selectedLangCode = edition.languageCode
                        onSetPreferredLanguage(edition.languageCode)
                        onOpenEdition(edition.languageCode, prog?.lastPage, prog?.lastChapterIndex, null)
                    }
                )
            }



            // Bookmarks
            if (allBookmarks.isNotEmpty()) {
                item {
                    Text(
                        text = "Bookmarks (${allBookmarks.size})",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(allBookmarks, key = { "bm_${it.id}" }) { bm ->
                    val edLabel = category.editions.firstOrNull { it.languageCode == bm.languageCode }?.shortLabel
                        ?: bm.languageCode.uppercase()
                    ScriptureBookmarkRow(
                        bookmark = bm,
                        editionLabel = edLabel,
                        onOpen = { onOpenEdition(bm.languageCode, bm.pageIndex, bm.chapterIndex, null) },
                        onDelete = { onDeleteBookmark(bm.id) }
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    // Dedicated Book Information / Sources & Licences Sheet
    if (showInfoSheet) {
        ModalBottomSheet(onDismissRequest = { showInfoSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Sources & Licences",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = category.summary,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                category.availableEditions.forEach { ed ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${ed.displayLabel} · ${ed.licenseName}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = extras.goldAccent
                        )
                        Text(
                            text = ed.attribution,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                companionBooks.forEach { cBook ->
                    HorizontalDivider()
                    Text(
                        text = cBook.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    cBook.editions.filter { it.available }.forEach { ed ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${ed.displayLabel} · ${ed.licenseName}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = extras.goldAccent
                            )
                            Text(
                                text = ed.attribution,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (isHinduismHub) {
                    additionalBooks.forEach { veda ->
                        HorizontalDivider()
                        Text(
                            text = "${veda.scriptureTitle} (${veda.originalTitle})",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        veda.availableEditions.forEach { ed ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${ed.displayLabel} · ${ed.licenseName}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = extras.goldAccent
                                )
                                Text(
                                    text = ed.attribution,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HinduScriptureBookCard(
    indexLabel: String,
    scripture: ReligiousCategory,
    statsLabel: String,
    buttonLabel: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val extras = LocalLumoraColors.current
    val editionsLabel = scripture.availableEditions.joinToString(", ") { it.shortLabel }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScriptureCoverArt(
                    coverDrawable = scripture.coverDrawable,
                    contentDescription = "${scripture.scriptureTitle} cover",
                    accentHex = scripture.accentColorHex,
                    goldHex = scripture.secondaryColorHex,
                    elevation = 6.dp,
                    cornerRadius = 8.dp,
                    modifier = Modifier
                        .width(82.dp)
                        .aspectRatio(3f / 4f)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = indexLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = extras.goldAccent
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = scripture.scriptureTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = scripture.originalTitle,
                        style = MaterialTheme.typography.titleSmall.copy(color = extras.goldAccent)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = statsLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${scripture.availableEditions.size} Editions: $editionsLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepNavy,
                    contentColor = BrightGold
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("${testTag}_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = buttonLabel,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CleanEditionRowCard(
    edition: ScriptureEdition,
    lastPage: Int,
    totalPages: Int,
    bookmarkCount: Int,
    hasProgress: Boolean,
    onOpen: () -> Unit,
) {
    val extras = LocalLumoraColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
            .testTag("religious_edition_${edition.languageCode}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = edition.displayLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = edition.editionTitle + if (bookmarkCount > 0) " · $bookmarkCount saved" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Read ${edition.shortLabel}",
                    tint = extras.goldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (hasProgress && totalPages > 0) {
                Spacer(Modifier.height(10.dp))
                val ratio = ((lastPage + 1).toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = extras.goldAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun TafsirMainBookCard(
    book: CompanionBook,
    bookLabel: String,
    editionsLabel: String,
    volumeCount: Int,
    cardTestTag: String,
    buttonTestTag: String,
    onClick: () -> Unit,
) {
    val extras = LocalLumoraColors.current
    val primaryEd = book.editions.firstOrNull { it.available }
    val sectionsCount = primaryEd?.sectionCount ?: 0
    val isAlMukhtasar = book.bookId == "al_mukhtasar"
    val coverEnglish = if (isAlMukhtasar) "AL-MUKHTASAR" else "TAZKIRUL QURAN"
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(cardTestTag)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TafsirBookCover(
                    volumeLabel = if (volumeCount > 0) "$volumeCount Vols" else "Tafsir",
                    arabicTitle = book.arabicTitle,
                    englishTitle = coverEnglish,
                    topColor = if (isAlMukhtasar) androidx.compose.ui.graphics.Color(0xFF1D2D50) else androidx.compose.ui.graphics.Color(0xFF143C34),
                    baseColor = if (isAlMukhtasar) androidx.compose.ui.graphics.Color(0xFF13203C) else androidx.compose.ui.graphics.Color(0xFF0E2B26),
                    bottomColor = if (isAlMukhtasar) androidx.compose.ui.graphics.Color(0xFF0B1326) else androidx.compose.ui.graphics.Color(0xFF091E1B),
                    elevation = 6.dp,
                    modifier = Modifier
                        .width(82.dp)
                        .aspectRatio(3f / 4f)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bookLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.7.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = extras.goldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = book.arabicTitle,
                        style = MaterialTheme.typography.titleSmall.copy(color = extras.goldAccent),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$volumeCount Volumes · $sectionsCount Entries",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isAlMukhtasar) "Hindi · V1.0.0 · Tafsir Center" else if (book.availableEditions.size == 1) "1 Edition: $editionsLabel" else "${book.availableEditions.size} Editions: $editionsLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepNavy,
                    contentColor = BrightGold
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(buttonTestTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Read ${book.title}",
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ScriptureBookmarkRow(
    bookmark: ScriptureBookmarkEntity,
    editionLabel: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val extras = LocalLumoraColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Bookmark,
                contentDescription = null,
                tint = extras.goldAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$editionLabel · ${bookmark.chapterTitle}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (bookmark.snippet.isNotBlank()) {
                    Text(
                        text = bookmark.snippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Page ${bookmark.pageIndex + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.goldAccent
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete bookmark",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
