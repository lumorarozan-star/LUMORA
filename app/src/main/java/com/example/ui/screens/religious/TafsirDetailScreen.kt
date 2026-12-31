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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.example.data.religious.CompanionVolume
import com.example.ui.theme.LocalLumoraColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.viewmodel.ReligiousLibraryState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirDetailScreen(
    book: CompanionBook,
    religiousState: ReligiousLibraryState,
    onBack: () -> Unit,
    onSetPreferredLanguage: (languageCode: String) -> Unit = {},
    onOpenVolume: (volumeNumber: Int, languageCode: String, initialPage: Int?, initialChapterIndex: Int?) -> Unit,
) {
    val extras = LocalLumoraColors.current
    val availableEditions = remember(book.editions) { book.availableEditions }
    val pref = religiousState.preferenceFor(book.bookId)
    var selectedLangCode by remember(book.bookId, pref?.preferredLanguageCode, availableEditions) {
        mutableStateOf(
            book.editionFor(pref?.preferredLanguageCode)?.languageCode
                ?: availableEditions.firstOrNull()?.languageCode
                ?: ""
        )
    }
    val activeEdition = book.editionFor(selectedLangCode) ?: availableEditions.firstOrNull()
    var showInfoSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = book.title,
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
                        modifier = Modifier.testTag("tafsir_detail_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showInfoSheet = true },
                        modifier = Modifier.testTag("tafsir_info_btn")
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = "Book information and licences")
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
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Refined Editorial Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isAlMukhtasar = book.bookId == "al_mukhtasar"
                    TafsirBookCover(
                        volumeLabel = "${activeEdition?.volumeCount ?: 4} Volumes",
                        arabicTitle = book.arabicTitle,
                        englishTitle = if (isAlMukhtasar) "AL-MUKHTASAR" else "TAZKIRUL QURAN",
                        topColor = if (isAlMukhtasar) androidx.compose.ui.graphics.Color(0xFF1D2D50) else androidx.compose.ui.graphics.Color(0xFF143C34),
                        baseColor = if (isAlMukhtasar) androidx.compose.ui.graphics.Color(0xFF13203C) else androidx.compose.ui.graphics.Color(0xFF0E2B26),
                        bottomColor = if (isAlMukhtasar) androidx.compose.ui.graphics.Color(0xFF0B1326) else androidx.compose.ui.graphics.Color(0xFF091E1B),
                        modifier = Modifier
                            .width(114.dp)
                            .aspectRatio(3f / 4f)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAlMukhtasar) "ISLAM · SEPARATE COMMENTARY · V1.0.0" else "ISLAM · SEPARATE COMMENTARY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.8.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = extras.goldAccent
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = book.arabicTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = extras.goldAccent
                            )
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = activeEdition?.translatorOrEditor?.ifBlank { book.author } ?: book.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Book description
            item {
                Text(
                    text = book.description,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Interactive Language Selector — shows ONLY bundled, verified editions
            if (availableEditions.size > 1) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Select Edition",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(availableEditions, key = { "tafsir_lang_${it.languageCode}" }) { ed ->
                                FilterChip(
                                    selected = activeEdition?.languageCode == ed.languageCode,
                                    onClick = {
                                        selectedLangCode = ed.languageCode
                                        onSetPreferredLanguage(ed.languageCode)
                                    },
                                    label = { Text(ed.displayLabel) },
                                    modifier = Modifier.testTag("tafsir_lang_chip_${ed.languageCode}")
                                )
                            }
                        }
                    }
                }
            }

            // Edition details banner
            if (activeEdition != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = activeEdition.editionTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${activeEdition.volumeCount} Volumes · ${activeEdition.sectionCount} Sections · ${activeEdition.licenseName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.goldAccent
                            )
                        }
                    }
                }

                // Volumes List for selected bundled edition
                item {
                    Text(
                        text = "Volumes · ${activeEdition.shortLabel}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(
                    items = activeEdition.volumes,
                    key = { "${activeEdition.languageCode}_v${it.volumeNumber}" }
                ) { volume ->
                    val volScriptureId = "${book.bookId}_v${volume.volumeNumber}"
                    val prog = religiousState.progressFor(volScriptureId, activeEdition.languageCode)
                    val bmCount = religiousState.bookmarksFor(volScriptureId, activeEdition.languageCode).size
                    VolumeRowCard(
                        volume = volume,
                        bookmarkCount = bmCount,
                        lastPage = prog?.lastPage ?: 0,
                        totalPages = prog?.totalPages ?: 0,
                        hasProgress = prog != null && prog.lastReadAt > 0L,
                        onOpen = {
                            onOpenVolume(
                                volume.volumeNumber,
                                activeEdition.languageCode,
                                prog?.lastPage,
                                prog?.lastChapterIndex,
                            )
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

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
                    text = "Book Information & Licences",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
                HorizontalDivider()
                availableEditions.forEach { ed ->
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
                val unavailableEditions = remember(book.editions) { book.editions.filter { !it.available } }
                if (unavailableEditions.isNotEmpty()) {
                    HorizontalDivider()
                    unavailableEditions.forEach { ed ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${ed.displayLabel} · ${ed.licenseName}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = ed.unavailableReason,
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

@Composable
private fun VolumeRowCard(
    volume: CompanionVolume,
    bookmarkCount: Int,
    lastPage: Int,
    totalPages: Int,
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
            .testTag("tafsir_volume_${volume.volumeNumber}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = volume.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    val metaText = buildString {
                        append(volume.arabicTitle)
                        append(" · ${volume.sectionCount} sections")
                        if (bookmarkCount > 0) append(" · $bookmarkCount saved")
                    }
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Open ${volume.title}",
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
