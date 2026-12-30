package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookEntity
import com.example.data.local.BookLanguage
import com.example.data.reader.AssetTocItem
import com.example.ui.components.BookCoverArt
import com.example.ui.components.PermissionRow
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalLumoraColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.viewmodel.LumoraUiState

@Composable
fun BookDetailScreen(
    bookId: String,
    uiState: LumoraUiState,
    onBack: () -> Unit,
    onReadBook: (String, Int?, BookLanguage) -> Unit,
    onSetBookLanguage: (String, BookLanguage) -> Unit = { _, _ -> },
    onToggleLibrary: (BookEntity) -> Unit,
    onToggleFavorite: (BookEntity) -> Unit,
    onLoadToc: suspend (BookEntity, BookLanguage) -> List<AssetTocItem> = { _, _ -> emptyList() },
    modifier: Modifier = Modifier,
) {
    val book = uiState.books.find { it.id == bookId } ?: uiState.allBooks.find { it.id == bookId }
    val extras = LocalLumoraColors.current

    if (book == null) {
        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Book not found.", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Go Back") }
        }
        return
    }

    val category = uiState.categoryMap[book.categoryId]
    var selectedLang by remember(book.id, book.preferredLanguage) {
        mutableStateOf(book.selectedLanguage)
    }
    val roomChapters = uiState.chaptersByBook[book.id].orEmpty()
    var tocItems by remember(book.id, roomChapters.size, book.assetPath, selectedLang) {
        mutableStateOf(
            if (selectedLang == BookLanguage.ENGLISH) {
                roomChapters.mapIndexed { idx, ch -> AssetTocItem(idx, ch.title, ch.isSubchapter) }
            } else emptyList()
        )
    }
    LaunchedEffect(book.id, roomChapters.size, book.assetPath, selectedLang) {
        if (selectedLang == BookLanguage.ENGLISH && roomChapters.isEmpty() && !book.assetPath.isNullOrBlank()) {
            tocItems = onLoadToc(book, selectedLang)
        } else if (selectedLang == BookLanguage.HINGLISH && book.hasCompleteHinglish && !book.hinglishAssetPath.isNullOrBlank()) {
            tocItems = onLoadToc(book, selectedLang)
        } else if (selectedLang == BookLanguage.HINGLISH) {
            tocItems = emptyList()
        }
    }
    var showAllToc by remember(book.id) { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        // Hero Header with book cover (custom uploaded cover or generated cloth-bound cover)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(category?.colorHex ?: 0xFF0B162C), DeepNavy)
                        )
                    )
                    .padding(bottom = 26.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_btn")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFFF6F2E9)
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onToggleFavorite(book) },
                                modifier = Modifier.testTag("detail_favorite_btn")
                            ) {
                                Icon(
                                    imageVector = if (book.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (book.isFavorite) "Remove favourite" else "Add favourite",
                                    tint = if (book.isFavorite) BrightGold else Color(0xFFF6F2E9)
                                )
                            }
                            IconButton(
                                onClick = { onToggleLibrary(book) },
                                modifier = Modifier.testTag("detail_library_icon_btn")
                            ) {
                                Icon(
                                    imageVector = if (book.isSavedInLibrary) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (book.isSavedInLibrary) "Saved in library" else "Save to library",
                                    tint = if (book.isSavedInLibrary) BrightGold else Color(0xFFF6F2E9)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BookCoverArt(
                            book = book,
                            category = category,
                            showSubtitle = true,
                            modifier = Modifier.width(168.dp)
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = (category?.name ?: "ARCHIVE").uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = BrightGold,
                                letterSpacing = 1.4.sp
                            )
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = PlayfairDisplayFamily,
                                color = Color(0xFFF7F4EC),
                                fontWeight = FontWeight.Bold
                            ),
                            textAlign = TextAlign.Center
                        )
                        if (book.subtitle.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = book.subtitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color(0xFFD2DAE8)
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = book.author,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color(0xFFE7E2D6)
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = Color(0x28E3C271),
                            border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = buildString {
                                    append(book.licenseName)
                                    if (book.publicationYear.isNotBlank()) {
                                        append(" • ${book.publicationYear}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = BrightGold,
                                    letterSpacing = 0.4.sp
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Primary Reader & Library Actions (Strictly NO download, export, or file-sharing buttons)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Language Edition Selector (Cover remains identical across English & Hinglish)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Reading Language",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BookLanguage.entries.forEach { lang ->
                                val isSelected = selectedLang == lang
                                val isAvailable = if (lang == BookLanguage.ENGLISH) book.hasCompleteContent else book.hasCompleteHinglish
                                val langReadAt = book.lastReadAtFor(lang)
                                val langPage = book.lastPageFor(lang)
                                val statusLine = when {
                                    isAvailable && langReadAt > 0L -> "p. ${langPage + 1} of ${book.totalPagesFor(lang)}"
                                    isAvailable -> "Complete"
                                    else -> "Not Available Yet"
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) extras.goldSubtleBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) extras.goldAccent else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            selectedLang = lang
                                            onSetBookLanguage(book.id, lang)
                                        }
                                        .testTag("detail_lang_${lang.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = lang.label,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected && !extras.isDark) DeepNavy else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = statusLine,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isAvailable) extras.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val selectedAvailable = if (selectedLang == BookLanguage.ENGLISH) book.hasCompleteContent else book.hasCompleteHinglish
                val selectedLastAt = book.lastReadAtFor(selectedLang)
                val selectedLastPage = book.lastPageFor(selectedLang)

                Button(
                    onClick = { onReadBook(book.id, null, selectedLang) },
                    enabled = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (extras.isDark) BrightGold else DeepNavy,
                        contentColor = if (extras.isDark) Color(0xFF060B15) else Color(0xFFF7F4EC)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("read_book_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = when {
                            selectedLang == BookLanguage.HINGLISH && !book.hasCompleteHinglish -> "View Hinglish Status"
                            !selectedAvailable -> "Full Text Not Yet Added"
                            selectedLastAt > 0L -> "Continue ${selectedLang.label} (p. ${selectedLastPage + 1})"
                            else -> "Read in ${selectedLang.label}"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (selectedLang == BookLanguage.HINGLISH && !book.hasCompleteHinglish) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = extras.goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Full Hinglish edition is not available yet. The complete English edition is ready to read.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (!book.hasCompleteContent) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = extras.goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Full text for this title has not been added yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { onToggleLibrary(book) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_to_library_btn")
                ) {
                    Icon(
                        imageVector = if (book.isSavedInLibrary) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (book.isSavedInLibrary) "Saved in My Library" else "Add to My Library")
                }
            }
        }

        // Table of Contents (shown for bundled offline books & admin-managed chapters)
        if (tocItems.isNotEmpty()) {
            val visibleToc = if (showAllToc || tocItems.size <= 16) tocItems else tocItems.take(16)
            item {
                DetailSectionCard(title = "Table of Contents (${tocItems.size})") {
                    visibleToc.forEachIndexed { listPos, ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onReadBook(book.id, ch.index, selectedLang) }
                                .padding(
                                    start = if (ch.isSubchapter) 18.dp else 0.dp,
                                    top = 10.dp,
                                    bottom = 10.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (ch.isSubchapter) "↳ ${ch.title}" else ch.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (ch.isSubchapter) FontWeight.Normal else FontWeight.SemiBold,
                                    color = if (ch.isSubchapter) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Read",
                                style = MaterialTheme.typography.labelSmall.copy(color = extras.goldAccent)
                            )
                        }
                        if (listPos < visibleToc.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                    if (tocItems.size > 16) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { showAllToc = !showAllToc },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (showAllToc) "Show Fewer Chapters" else "Show All ${tocItems.size} Chapters")
                        }
                    }
                }
            }
        }

        // Description & Metadata Card
        item {
            DetailSectionCard(title = "About This Book") {
                Text(
                    text = book.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))
                MetadataRow("Subject", book.subject)
                MetadataRow("Edition", book.edition)
                MetadataRow("Publication", book.publicationYear)
                MetadataRow("Language", book.language)
                MetadataRow("Source", book.sourceName)
            }
        }

        // Reader Ratings Card (shown only when a real rating has been fetched)
        if (!book.ratingText.equals("Not fetched offline", ignoreCase = true) && book.ratingText.isNotBlank()) {
            item {
                DetailSectionCard(title = "Reader Rating & Source") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = extras.goldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = book.ratingText,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = book.ratingSource,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Copyright, Attribution & Legal Licence Information
        item {
            DetailSectionCard(title = "Copyright, Attribution & Licence") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${book.licenseName} • ${book.copyrightStatus}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = book.licenseSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (book.attributionText.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Attribution: ${book.attributionText}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                PermissionRow(
                    label = "In-App Reading",
                    allowed = book.allowOnlineRead || book.hasCompleteContent,
                    detail = "Displayed directly inside LUMORA's built-in reader"
                )
                PermissionRow(
                    label = "Redistribution & Embedding",
                    allowed = book.allowRedistribution || book.rightsVerified,
                    detail = if (book.rightsVerified) "Verified by library administrator" else "Verify permissions before embedding"
                )
                PermissionRow(
                    label = "Commercial Use",
                    allowed = book.allowCommercialUse,
                    detail = if (book.allowCommercialUse) "Permitted under licence terms" else "Restricted / Non-commercial"
                )
                val licLower = book.licenseName.lowercase()
                val translationDetail = when {
                    "public domain" in licLower -> "Public Domain — translation permitted without restriction"
                    "by-nc-sa" in licLower -> "Permitted under CC BY-NC-SA 4.0 with attribution, non-commercial, ShareAlike"
                    "by-nc" in licLower -> "Permitted under CC BY-NC 4.0 with attribution, non-commercial"
                    "by-sa" in licLower -> "Permitted under CC BY-SA 4.0 with attribution and ShareAlike"
                    "by" in licLower -> "Permitted under CC BY 4.0 with attribution"
                    else -> "Verify translation rights for this edition"
                }
                PermissionRow(
                    label = "Translation (Hinglish)",
                    allowed = "public domain" in licLower || "cc by" in licLower,
                    detail = translationDetail
                )
            }
        }
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 7.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.35f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.65f)
        )
    }
}
