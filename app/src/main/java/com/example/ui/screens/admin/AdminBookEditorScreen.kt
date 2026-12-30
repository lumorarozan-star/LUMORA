package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BookEntity
import com.example.data.local.ContentSourceType
import com.example.ui.components.BookCoverArt
import com.example.ui.theme.LocalLumoraColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.viewmodel.LumoraUiState
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun AdminBookEditorScreen(
    bookId: String?,
    uiState: LumoraUiState,
    onBack: () -> Unit,
    onSaveBook: suspend (BookEntity) -> Result<BookEntity>,
    onAttachCover: (String, Uri) -> Unit,
    onImportContent: (BookEntity, Uri) -> Unit,
    onFetchOnlineContent: (BookEntity, String?) -> Unit,
    onOpenChapters: (String) -> Unit,
    onPreviewBook: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val existing = remember(bookId, uiState.allBooks) {
        if (bookId == null) null else uiState.allBooks.find { it.id == bookId }
    }
    val stableBookId = remember(bookId) { bookId ?: "book_${UUID.randomUUID().toString().take(8)}" }

    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var subtitle by remember(existing?.id) { mutableStateOf(existing?.subtitle.orEmpty()) }
    var author by remember(existing?.id) { mutableStateOf(existing?.author.orEmpty()) }
    var categoryId by remember(existing?.id) { mutableStateOf(existing?.categoryId ?: uiState.categories.firstOrNull()?.id.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var subject by remember(existing?.id) { mutableStateOf(existing?.subject.orEmpty()) }
    var keywords by remember(existing?.id) { mutableStateOf(existing?.keywords.orEmpty()) }
    var publicationYear by remember(existing?.id) { mutableStateOf(existing?.publicationYear.orEmpty()) }
    var edition by remember(existing?.id) { mutableStateOf(existing?.edition.orEmpty()) }
    var language by remember(existing?.id) { mutableStateOf(existing?.language ?: "English") }
    var sourceName by remember(existing?.id) { mutableStateOf(existing?.sourceName.orEmpty()) }
    var sourceUrl by remember(existing?.id) { mutableStateOf(existing?.sourceUrl.orEmpty()) }
    var remoteFetchUrl by remember(existing?.id) { mutableStateOf("") }
    var gutenbergIdText by remember(existing?.id) { mutableStateOf(existing?.gutenbergId?.toString().orEmpty()) }
    var licenseName by remember(existing?.id) { mutableStateOf(existing?.licenseName ?: "Public Domain") }
    var licenseSummary by remember(existing?.id) { mutableStateOf(existing?.licenseSummary.orEmpty()) }
    var attributionText by remember(existing?.id) { mutableStateOf(existing?.attributionText.orEmpty()) }
    var rightsVerified by remember(existing?.id) { mutableStateOf(existing?.rightsVerified ?: false) }
    var isPublished by remember(existing?.id) { mutableStateOf(existing?.isPublished ?: false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val extras = LocalLumoraColors.current

    fun buildBookEntity(): BookEntity {
        val base = existing ?: BookEntity(
            id = stableBookId,
            categoryId = categoryId,
            title = title.trim(),
            author = author.trim(),
            description = description.trim(),
            subject = subject.trim().ifBlank { "General" },
            keywords = keywords.trim(),
            publicationYear = publicationYear.trim().ifBlank { "Unknown" },
            edition = edition.trim().ifBlank { "1st Edition" },
            sourceName = sourceName.trim().ifBlank { "Admin Library" },
            sourceUrl = sourceUrl.trim(),
            licenseName = licenseName.trim().ifBlank { "Verify Licence" },
            licenseSummary = licenseSummary.trim(),
            copyrightStatus = if (licenseName.contains("Public Domain", true)) "Public Domain" else "Licensed Open Resource",
            allowOnlineRead = true,
            allowPdfAccess = false,
            allowDownload = false,
            allowRedistribution = rightsVerified,
            allowCommercialUse = false,
            reviewNote = "",
            isPublished = isPublished,
            contentSourceType = ContentSourceType.METADATA_ONLY.name,
            addedOrder = (uiState.allBooks.maxOfOrNull { it.addedOrder } ?: 0) + 1,
        )
        return base.copy(
            categoryId = categoryId,
            title = title.trim(),
            subtitle = subtitle.trim(),
            author = author.trim(),
            description = description.trim(),
            subject = subject.trim().ifBlank { "General" },
            keywords = keywords.trim(),
            publicationYear = publicationYear.trim(),
            edition = edition.trim(),
            language = language.trim().ifBlank { "English" },
            sourceName = sourceName.trim(),
            sourceUrl = sourceUrl.trim(),
            gutenbergId = gutenbergIdText.trim().toIntOrNull(),
            licenseName = licenseName.trim(),
            licenseSummary = licenseSummary.trim(),
            attributionText = attributionText.trim(),
            allowRedistribution = rightsVerified,
            rightsVerified = rightsVerified,
            isPublished = isPublished && rightsVerified && (existing?.hasCompleteContent == true || uiState.chapterCountFor(stableBookId) > 0),
        )
    }

    // Zero-permission Photo Picker for book cover image
    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onSaveBook(buildBookEntity())
                saved.onSuccess { onAttachCover(it.id, uri) }
            }
        }
    }

    // Zero-permission Document Picker for importing legal TXT / HTML / EPUB / PDF book content
    val contentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onSaveBook(buildBookEntity())
                saved.onSuccess { onImportContent(it, uri) }
            }
        }
    }

    val isBusy = uiState.isBusyImporting && uiState.busyBookId == stableBookId
    val chapterCount = uiState.chapterCountFor(stableBookId)
    val previewBook = existing ?: buildBookEntity()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = if (existing == null) "Add Book" else "Edit Book",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            if (existing != null) {
                IconButton(onClick = { onPreviewBook(existing.id) }) {
                    Icon(Icons.Outlined.Visibility, contentDescription = "Preview", tint = extras.goldAccent)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cover Picker Preview Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BookCoverArt(
                            book = previewBook.copy(
                                title = title.ifBlank { "New Book" },
                                author = author.ifBlank { "Author Name" }
                            ),
                            category = uiState.categoryMap[categoryId],
                            modifier = Modifier.width(78.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Book Cover", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "Upload a legally usable cover image or keep the generated classic cloth-bound cover.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    if (title.isBlank() || author.isBlank()) {
                                        validationError = "Enter Title and Author before uploading a cover."
                                    } else {
                                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Choose Cover")
                            }
                        }
                    }
                }
            }

            // Core Metadata Fields
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; validationError = null },
                        label = { Text("Book Title *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_book_title_input")
                    )
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text("Subtitle") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it; validationError = null },
                        label = { Text("Author(s) *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_book_author_input")
                    )
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = categoryId == cat.id,
                                onClick = { categoryId = cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = publicationYear,
                            onValueChange = { publicationYear = it },
                            label = { Text("Year") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = edition,
                            onValueChange = { edition = it },
                            label = { Text("Edition") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = language,
                            onValueChange = { language = it },
                            label = { Text("Language") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = keywords,
                        onValueChange = { keywords = it },
                        label = { Text("Search Keywords") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Content Integration (Hybrid: Chapters + File Import + Authorized Remote URL)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Complete Book Content ($chapterCount chapters)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Import legally reusable TXT, HTML, EPUB, or PDF content, manage chapters manually, or pull an authorized HTTPS text/HTML edition.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                enabled = !isBusy,
                                onClick = {
                                    if (title.isBlank() || author.isBlank()) {
                                        validationError = "Enter Title and Author first."
                                    } else {
                                        contentPicker.launch(
                                            arrayOf("text/plain", "text/html", "application/epub+zip", "application/pdf")
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import File")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (title.isBlank() || author.isBlank()) {
                                        validationError = "Enter Title and Author first."
                                    } else {
                                        scope.launch {
                                            onSaveBook(buildBookEntity()).onSuccess { onOpenChapters(it.id) }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Chapters")
                            }
                        }

                        OutlinedTextField(
                            value = remoteFetchUrl,
                            onValueChange = { remoteFetchUrl = it },
                            label = { Text("Authorized HTTPS TXT/HTML URL (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = gutenbergIdText,
                            onValueChange = { gutenbergIdText = it.filter(Char::isDigit) },
                            label = { Text("Verified Project Gutenberg ID (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            enabled = !isBusy && (remoteFetchUrl.isNotBlank() || gutenbergIdText.isNotBlank()),
                            onClick = {
                                if (title.isBlank() || author.isBlank()) {
                                    validationError = "Enter Title and Author first."
                                } else {
                                    scope.launch {
                                        onSaveBook(buildBookEntity()).onSuccess { saved ->
                                            onFetchOnlineContent(saved, remoteFetchUrl.ifBlank { null })
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Importing Content…")
                            } else {
                                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Load From Authorized Online Source")
                            }
                        }
                    }
                }
            }

            // Copyright, Attribution & Verification
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Copyright, Attribution & Publishing", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = sourceName,
                            onValueChange = { sourceName = it },
                            label = { Text("Content Source Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = sourceUrl,
                            onValueChange = { sourceUrl = it },
                            label = { Text("Official Source Reference URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = licenseName,
                            onValueChange = { licenseName = it },
                            label = { Text("Licence (e.g. Public Domain, CC BY 4.0)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = licenseSummary,
                            onValueChange = { licenseSummary = it },
                            label = { Text("Licence Summary") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = attributionText,
                            onValueChange = { attributionText = it },
                            label = { Text("Required Attribution Text") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = rightsVerified, onCheckedChange = { rightsVerified = it })
                            Text(
                                "I have verified redistribution & in-app embedding rights for this book.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Publish in Public Catalog", style = MaterialTheme.typography.titleSmall)
                            Switch(checked = isPublished, onCheckedChange = { isPublished = it })
                        }
                    }
                }
            }

            if (!validationError.isNullOrBlank()) {
                item {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        when {
                            title.isBlank() -> validationError = "Book title is required."
                            author.isBlank() -> validationError = "Author name is required."
                            isPublished && !rightsVerified -> validationError = "Verify copyright & embedding permissions before publishing."
                            else -> scope.launch {
                                onSaveBook(buildBookEntity()).onSuccess { onBack() }
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_save_book_btn")
                ) {
                    Text("Save Book")
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}
