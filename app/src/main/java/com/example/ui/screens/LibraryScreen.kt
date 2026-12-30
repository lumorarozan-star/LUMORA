package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookEntity
import com.example.data.local.BookLanguage
import com.example.ui.components.BookListRowCard
import com.example.ui.components.EditorialEmptyState
import com.example.ui.theme.LocalLumoraColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.viewmodel.LumoraUiState

private enum class LibraryFilter(val label: String) {
    SAVED("Saved"),
    FAVORITES("Favourites"),
    HISTORY("History"),
    BOOKMARKS("Bookmarks"),
}

@Composable
fun LibraryScreen(
    uiState: LumoraUiState,
    onBookClick: (String) -> Unit,
    onOpenReaderPage: (String, Int?, BookLanguage) -> Unit,
    onRemoveFromLibrary: (BookEntity) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onExploreClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeFilter by remember { mutableStateOf(LibraryFilter.SAVED) }
    val extras = LocalLumoraColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My Library",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.testTag("library_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings and About",
                        tint = extras.goldAccent
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LibraryFilter.entries) { filter ->
                val count = when (filter) {
                    LibraryFilter.SAVED -> uiState.savedLibraryBooks.size
                    LibraryFilter.FAVORITES -> uiState.favoriteBooks.size
                    LibraryFilter.HISTORY -> uiState.continueReadingBooks.size
                    LibraryFilter.BOOKMARKS -> uiState.bookmarks.size
                }
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = { Text("${filter.label} ($count)") }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (activeFilter) {
            LibraryFilter.BOOKMARKS -> {
                if (uiState.bookmarks.isEmpty()) {
                    EditorialEmptyState(
                        title = "No bookmarks yet",
                        message = "Open any book inside the LUMORA Reader and tap the bookmark icon to keep passages close at hand.",
                        actionLabel = "Explore Books",
                        onAction = onExploreClick
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.bookmarks, key = { it.id }) { bm ->
                            val book = uiState.books.find { it.id == bm.bookId }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenReaderPage(bm.bookId, bm.pageIndex, bm.bookLanguage) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bookmark,
                                        contentDescription = null,
                                        tint = extras.goldAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = book?.title ?: "Book",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = PlayfairDisplayFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${bm.bookLanguage.shortLabel} • Page ${bm.pageIndex + 1} • ${bm.chapterTitle}",
                                            style = MaterialTheme.typography.labelSmall.copy(color = extras.goldAccent)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = bm.snippet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete bookmark",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(20.dp)) }
                    }
                }
            }
            else -> {
                val books = when (activeFilter) {
                    LibraryFilter.SAVED -> uiState.savedLibraryBooks
                    LibraryFilter.FAVORITES -> uiState.favoriteBooks
                    LibraryFilter.HISTORY -> uiState.continueReadingBooks
                    LibraryFilter.BOOKMARKS -> emptyList()
                }
                if (books.isEmpty()) {
                    val (title, msg) = when (activeFilter) {
                        LibraryFilter.SAVED -> "No saved books yet" to "Save books to build your reading list."
                        LibraryFilter.FAVORITES -> "No favourites yet" to "Tap the heart on any book to save it here."
                        LibraryFilter.HISTORY -> "No reading history yet" to "Open a book to track your progress."
                        else -> "" to ""
                    }
                    EditorialEmptyState(
                        title = title,
                        message = msg,
                        actionLabel = "Explore Books",
                        onAction = onExploreClick
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(books, key = { it.id }) { book ->
                            Column {
                                BookListRowCard(
                                    book = book,
                                    category = uiState.categoryMap[book.categoryId],
                                    onClick = { onBookClick(book.id) },
                                    showProgress = true
                                )
                                if (activeFilter == LibraryFilter.SAVED) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Text(
                                            text = "Remove from Library",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onRemoveFromLibrary(book) }
                                                .padding(horizontal = 12.dp, vertical = 14.dp)
                                        )
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(20.dp)) }
                    }
                }
            }
        }
    }
}
