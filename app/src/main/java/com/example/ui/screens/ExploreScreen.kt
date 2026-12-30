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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookSortOption
import com.example.data.local.CategoryEntity
import com.example.ui.components.BookListRowCard
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.categoryIcon
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalLumoraColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.viewmodel.LumoraUiState

@Composable
fun ExploreScreen(
    uiState: LumoraUiState,
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalCurated = uiState.books.count { !it.isUserImported }
    val extras = LocalLumoraColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Categories",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$totalCurated books · ${uiState.categories.size} categories",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 162.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(uiState.categories, key = { it.id }) { category ->
                val count = uiState.books.count { it.categoryId == category.id && !it.isUserImported }
                ExploreCategoryCard(
                    category = category,
                    availableBooks = count,
                    onClick = { onCategoryClick(category.id) }
                )
            }
        }
    }
}

@Composable
private fun ExploreCategoryCard(
    category: CategoryEntity,
    availableBooks: Int,
    onClick: () -> Unit,
) {
    val accent = Color(category.colorHex)
    val progress = (availableBooks.toFloat() / category.targetBookCount.coerceAtLeast(1)).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("explore_category_${category.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(accent, DeepNavy)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category.iconKey),
                    contentDescription = category.name,
                    tint = BrightGold,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = category.shortDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "$availableBooks ${if (availableBooks == 1) "book" else "books"}",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = LocalLumoraColors.current.goldAccent,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }
}

@Composable
fun CategoryDetailScreen(
    categoryId: String,
    uiState: LumoraUiState,
    onBack: () -> Unit,
    onBookClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val category = uiState.categoryMap[categoryId]
    var sortOption by remember { mutableStateOf(BookSortOption.RECENT) }
    var licenseFilter by remember { mutableStateOf<String?>(null) }
    var completeOnly by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val filteredBooks = remember(uiState.books, categoryId, sortOption, licenseFilter, completeOnly) {
        uiState.booksInCategory(categoryId, sortOption, completeOnly).filter { book ->
            when (licenseFilter) {
                "PD" -> book.copyrightStatus.contains("Public Domain", ignoreCase = true)
                "OPENSTAX" -> book.sourceName.contains("OpenStax", ignoreCase = true)
                else -> true
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header Band
        val accent = Color(category?.colorHex ?: 0xFF0B162C)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(colors = listOf(accent, DeepNavy))
                )
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("category_back_btn")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFFF6F2E9)
                        )
                    }
                    Box {
                        TextButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier.testTag("category_sort_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Sort,
                                contentDescription = null,
                                tint = BrightGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = sortOption.label,
                                color = BrightGold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            BookSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    onClick = {
                                        sortOption = option
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(
                        text = category?.name ?: "Category",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = PlayfairDisplayFamily,
                            color = Color(0xFFF7F4EC),
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = category?.shortDescription.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFFD5DCEA)
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${filteredBooks.size} ${if (filteredBooks.size == 1) "book" else "books"}",
                        style = MaterialTheme.typography.labelSmall.copy(color = BrightGold)
                    )
                }
            }
        }

        // Simple Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = licenseFilter == null && !completeOnly,
                    onClick = {
                        licenseFilter = null
                        completeOnly = false
                    },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
            item {
                FilterChip(
                    selected = licenseFilter == "PD",
                    onClick = { licenseFilter = if (licenseFilter == "PD") null else "PD" },
                    label = { Text("Public Domain") }
                )
            }
            item {
                FilterChip(
                    selected = licenseFilter == "OPENSTAX",
                    onClick = { licenseFilter = if (licenseFilter == "OPENSTAX") null else "OPENSTAX" },
                    label = { Text("OpenStax") }
                )
            }
        }

        if (filteredBooks.isEmpty()) {
            EditorialEmptyState(
                title = "No matching books",
                message = "Try adjusting your filters.",
                actionLabel = "Reset Filters",
                onAction = {
                    licenseFilter = null
                    completeOnly = false
                }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredBooks, key = { it.id }) { book ->
                    BookListRowCard(
                        book = book,
                        category = category,
                        onClick = { onBookClick(book.id) },
                        showProgress = book.lastReadAt > 0L
                    )
                }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }
}
