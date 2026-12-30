package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookEntity
import com.example.ui.components.BookCoverArt
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalLumoraColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.viewmodel.LumoraUiState

private enum class AdminBookFilter(val label: String) {
    ALL("All"),
    COMPLETE("Complete"),
    PUBLISHED("Published"),
    DRAFTS("Drafts"),
    MISSING_CONTENT("Needs Content"),
}

@Composable
fun AdminBookManagerScreen(
    uiState: LumoraUiState,
    onBack: () -> Unit,
    onLockSession: () -> Unit,
    onAddBook: () -> Unit,
    onEditBook: (String) -> Unit,
    onManageChapters: (String) -> Unit,
    onPreviewBook: (String) -> Unit,
    onTogglePublished: (BookEntity, Boolean) -> Unit,
    onDeleteBook: (BookEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalLumoraColors.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AdminBookFilter.ALL) }
    var pendingDelete by remember { mutableStateOf<BookEntity?>(null) }

    val totalCount = uiState.allBooks.size
    val publishedCount = uiState.allBooks.count { it.isPublished }
    val completeCount = uiState.allBooks.count { it.hasCompleteContent }
    val draftCount = totalCount - publishedCount

    val filteredBooks = remember(uiState.allBooks, query, filter) {
        val q = query.trim().lowercase()
        uiState.allBooks.filter { book ->
            val matchesQuery = q.isEmpty() ||
                book.title.lowercase().contains(q) ||
                book.author.lowercase().contains(q) ||
                book.licenseName.lowercase().contains(q)
            val matchesFilter = when (filter) {
                AdminBookFilter.ALL -> true
                AdminBookFilter.COMPLETE -> book.hasCompleteContent
                AdminBookFilter.PUBLISHED -> book.isPublished
                AdminBookFilter.DRAFTS -> !book.isPublished
                AdminBookFilter.MISSING_CONTENT -> !book.hasCompleteContent
            }
            matchesQuery && matchesFilter
        }.sortedWith(compareByDescending<BookEntity> { it.hasCompleteContent }.thenBy { it.addedOrder })
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddBook,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Add Book") },
                containerColor = if (extras.isDark) BrightGold else DeepNavy,
                contentColor = if (extras.isDark) Color(0xFF060B15) else BrightGold,
                modifier = Modifier.testTag("admin_add_book_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_manager_back_btn")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text(
                            text = "Book Manager",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Protected Content Studio",
                            style = MaterialTheme.typography.labelSmall.copy(color = extras.goldAccent)
                        )
                    }
                }
                IconButton(onClick = onLockSession, modifier = Modifier.testTag("admin_lock_btn")) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Lock admin session",
                        tint = extras.goldAccent
                    )
                }
            }

            // Stats Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminStatChip("Total", "$totalCount", Modifier.weight(1f))
                AdminStatChip("Complete", "$completeCount", Modifier.weight(1f))
                AdminStatChip("Published", "$publishedCount", Modifier.weight(1f))
                AdminStatChip("Drafts", "$draftCount", Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search catalog to manage…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AdminBookFilter.entries) { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { filter = item },
                        label = { Text(item.label) }
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredBooks, key = { it.id }) { book ->
                    val category = uiState.categoryMap[book.categoryId]
                    val chapterCount = uiState.chapterCountFor(book.id)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BookCoverArt(
                                    book = book,
                                    category = category,
                                    modifier = Modifier.width(56.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = book.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = PlayfairDisplayFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = book.author,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    val chLabel = when {
                                        chapterCount > 0 -> "$chapterCount ch"
                                        !book.assetPath.isNullOrBlank() -> "Bundled"
                                        else -> "0 ch"
                                    }
                                    Text(
                                        text = "${category?.name ?: "Archive"} • $chLabel • ${book.sourceType.label}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (book.hasCompleteContent) extras.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Switch(
                                        checked = book.isPublished,
                                        onCheckedChange = { onTogglePublished(book, it) }
                                    )
                                    Text(
                                        text = if (book.isPublished) "Live" else "Draft",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { onEditBook(book.id) }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit")
                                }
                                TextButton(onClick = { onManageChapters(book.id) }) {
                                    Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Chapters")
                                }
                                TextButton(onClick = { onPreviewBook(book.id) }) {
                                    Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Preview")
                                }
                                IconButton(onClick = { pendingDelete = book }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete book",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete \"${target.title}\"?") },
            text = { Text("This permanently deletes the book, its stored chapters, cover image, and local bookmarks from LUMORA.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteBook(target)
                    pendingDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = LocalLumoraColors.current.goldAccent,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
