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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterFormat
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalLumoraColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.viewmodel.LumoraUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminChaptersScreen(
    bookId: String,
    uiState: LumoraUiState,
    onBack: () -> Unit,
    onPreviewBook: (String) -> Unit,
    onSaveChapter: (ChapterEntity, () -> Unit) -> Unit,
    onDeleteChapter: (ChapterEntity) -> Unit,
    onMoveChapter: (String, Long, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val book = uiState.allBooks.find { it.id == bookId }
    val chapters = uiState.chaptersByBook[bookId].orEmpty().sortedWith(compareBy<ChapterEntity> { it.orderIndex }.thenBy { it.id })
    val topLevelChapters = chapters.filter { !it.isSubchapter }
    val extras = LocalLumoraColors.current

    var editingChapter by remember { mutableStateOf<ChapterEntity?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var chapterToDelete by remember { mutableStateOf<ChapterEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingChapter = null
                    showEditorSheet = true
                },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Add Chapter") },
                containerColor = if (extras.isDark) BrightGold else DeepNavy,
                contentColor = if (extras.isDark) Color(0xFF060B15) else BrightGold,
                modifier = Modifier.testTag("admin_add_chapter_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text(
                            text = "Table of Contents",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = book?.title.orEmpty(),
                            style = MaterialTheme.typography.labelSmall.copy(color = extras.goldAccent),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = { onPreviewBook(bookId) }) {
                    Icon(Icons.Outlined.Visibility, contentDescription = "Preview book", tint = extras.goldAccent)
                }
            }

            if (chapters.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No chapters yet", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tap \"Add Chapter\" below to write HTML or Plain Text chapters and subchapters, or import a file from the Book Editor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp, top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(chapters, key = { _, ch -> ch.id }) { index, chapter ->
                        val wordCount = chapter.body.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = if (chapter.isSubchapter) 22.dp else 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (chapter.isSubchapter) "↳ ${chapter.title}" else "${index + 1}. ${chapter.title}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = "${chapter.format.label} • $wordCount words" +
                                                if (chapter.isSubchapter) " • Subchapter" else "",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = extras.goldAccent,
                                                fontSize = 10.sp
                                            )
                                        )
                                    }
                                    IconButton(
                                        enabled = index > 0,
                                        onClick = { onMoveChapter(bookId, chapter.id, true) }
                                    ) {
                                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up")
                                    }
                                    IconButton(
                                        enabled = index < chapters.lastIndex,
                                        onClick = { onMoveChapter(bookId, chapter.id, false) }
                                    ) {
                                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = {
                                        editingChapter = chapter
                                        showEditorSheet = true
                                    }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    TextButton(onClick = { chapterToDelete = chapter }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        ChapterEditorSheet(
            bookId = bookId,
            existing = editingChapter,
            nextOrderIndex = chapters.size,
            parentCandidates = topLevelChapters.filter { it.id != editingChapter?.id },
            onSave = { ch ->
                onSaveChapter(ch) { showEditorSheet = false }
            },
            onDismiss = { showEditorSheet = false }
        )
    }

    chapterToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { chapterToDelete = null },
            title = { Text("Delete \"${target.title}\"?") },
            text = { Text("This chapter will be removed from the book's table of contents.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteChapter(target)
                    chapterToDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { chapterToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChapterEditorSheet(
    bookId: String,
    existing: ChapterEntity?,
    nextOrderIndex: Int,
    parentCandidates: List<ChapterEntity>,
    onSave: (ChapterEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var format by remember(existing?.id) { mutableStateOf(existing?.format ?: ChapterFormat.PLAIN_TEXT) }
    var isSubchapter by remember(existing?.id) { mutableStateOf(existing?.isSubchapter ?: false) }
    var parentId by remember(existing?.id) { mutableStateOf(existing?.parentChapterId ?: parentCandidates.firstOrNull()?.id) }
    var body by remember(existing?.id) { mutableStateOf(existing?.body.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Add Chapter" else "Edit Chapter",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; error = null },
                label = { Text("Chapter Title *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChapterFormat.entries.forEach { f ->
                    FilterChip(
                        selected = format == f,
                        onClick = { format = f },
                        label = { Text(f.label) }
                    )
                }
            }
            if (parentCandidates.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Make Subchapter", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = isSubchapter, onCheckedChange = { isSubchapter = it })
                }
                if (isSubchapter) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Parent Chapter", style = MaterialTheme.typography.labelLarge)
                        parentCandidates.forEach { parent ->
                            FilterChip(
                                selected = parentId == parent.id,
                                onClick = { parentId = parent.id },
                                label = { Text(parent.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = body,
                onValueChange = { body = it; error = null },
                label = { Text(if (format == ChapterFormat.HTML) "HTML Body *" else "Plain Text Body *") },
                minLines = 7,
                maxLines = 14,
                modifier = Modifier.fillMaxWidth()
            )
            if (!error.isNullOrBlank()) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    when {
                        title.isBlank() -> error = "Chapter title is required."
                        body.isBlank() -> error = "Chapter content is required."
                        else -> onSave(
                            ChapterEntity(
                                id = existing?.id ?: 0L,
                                bookId = bookId,
                                title = title.trim(),
                                parentChapterId = if (isSubchapter) parentId else null,
                                orderIndex = existing?.orderIndex ?: nextOrderIndex,
                                contentFormat = format.name,
                                body = body.trim()
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Chapter")
            }
        }
    }
}
